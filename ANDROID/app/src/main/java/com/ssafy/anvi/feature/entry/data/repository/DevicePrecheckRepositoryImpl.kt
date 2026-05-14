package com.ssafy.anvi.feature.entry.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.core.network.NetworkClient
import com.ssafy.anvi.feature.entry.data.dto.AiDelegateRequest
import com.ssafy.anvi.feature.entry.data.dto.BatteryPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.CameraPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterResponse
import com.ssafy.anvi.feature.entry.data.dto.DeviceStatusRequest
import com.ssafy.anvi.feature.entry.data.dto.EnvironmentPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.IdentityPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.PrecheckDetailResponse
import com.ssafy.anvi.feature.entry.data.remote.DevicePrecheckApi

class DevicePrecheckRepositoryImpl(
    private val api: DevicePrecheckApi = NetworkClient.retrofit.create(DevicePrecheckApi::class.java)
) : DevicePrecheckRepository {
    private val gson = Gson()

    override suspend fun registerDevice(
        accessToken: String,
        deviceModel: String,
        osVersion: String,
        appVersion: String,
        deviceInfo: Map<String, Any>
    ): Result<DeviceRegisterResponse> {
        return runCatching {
            val response = api.registerDevice(
                authorization = "Bearer $accessToken",
                request = DeviceRegisterRequest(
                    deviceModel = deviceModel,
                    osVersion = osVersion,
                    appVersion = appVersion,
                    deviceInfo = deviceInfo
                )
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                return@runCatching body.data
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "기기 등록 요청에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    override suspend fun saveBatteryPrecheck(
        accessToken: String,
        deviceId: Int,
        batteryOptimizationOff: Boolean,
        deviceStatus: Map<String, Any>
    ): Result<Unit> {
        return runCatching {
            val response = api.saveBatteryPrecheck(
                authorization = "Bearer $accessToken",
                deviceId = deviceId,
                request = BatteryPrecheckRequest(
                    batteryOptimizationOff = batteryOptimizationOff,
                    deviceStatus = deviceStatus
                )
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                return@runCatching Unit
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "기기 상태 저장 요청에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    // 본인 확인 단계는 프론트에서 이름을 직접 비교하지 않고, 서버의 identityVerified 판정을 따른다.
    override suspend fun saveIdentityPrecheck(
        accessToken: String,
        deviceId: Int,
        extractedName: String
    ): Result<Boolean> {
        return runCatching {
            val response = api.saveIdentityPrecheck(
                authorization = "Bearer $accessToken",
                deviceId = deviceId,
                request = IdentityPrecheckRequest(
                    extractedName = extractedName
                )
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {

                // 백엔드가 examinee.name 과 OCR 이름을 비교한 결과를 그대로 사용한다.
                return@runCatching body.data.identityVerified == true
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "본인 확인 요청에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    // 360도 환경 촬영 통과 결과를 서버에 저장한다.
    // 위반 시 재촬영을 강제하므로 호출 시점에 environmentVerified 는 항상 true.
    override suspend fun saveEnvironmentPrecheck(
        accessToken: String,
        deviceId: Int,
        environmentVerified: Boolean
    ): Result<Unit> {
        return runCatching {
            val response = api.saveEnvironmentPrecheck(
                authorization = "Bearer $accessToken",
                deviceId = deviceId,
                request = EnvironmentPrecheckRequest(
                    environmentVerified = environmentVerified
                )
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                return@runCatching Unit
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "환경 점검 저장 요청에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    // 카메라 위치 점검 통과 결과를 서버에 저장한다.
    // AI 3단계 판정 통과 후 완료 버튼 클릭 시에만 호출되므로 항상 true.
    override suspend fun saveCameraPrecheck(
        accessToken: String,
        deviceId: Int,
        cameraPositionVerified: Boolean
    ): Result<Unit> {
        return runCatching {
            val response = api.saveCameraPrecheck(
                authorization = "Bearer $accessToken",
                deviceId = deviceId,
                request = CameraPrecheckRequest(
                    cameraPositionVerified = cameraPositionVerified
                )
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                return@runCatching Unit
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "카메라 위치 점검 저장 요청에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    // TFLite 초기화가 끝난 직후 실제 사용된 delegate 를 서버에 알린다.
    // delegate 는 "NPU" / "GPU" / "CPU" 중 하나. 그 외는 BE 가 400 으로 거부한다.
    override suspend fun updateAiDelegate(
        accessToken: String,
        deviceId: Int,
        aiDelegate: String
    ): Result<Unit> {
        return runCatching {
            val response = api.updateAiDelegate(
                authorization = "Bearer $accessToken",
                deviceId = deviceId,
                request = AiDelegateRequest(aiDelegate = aiDelegate)
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                return@runCatching Unit
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "AI 추론 자원 정보를 저장하지 못했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    // 서버에 저장된 4단계 사전점검 결과를 읽어 와서 시험 입장 복구 가능 여부를 판단한다.
    override suspend fun getPrecheck(
        accessToken: String,
        deviceId: Int
    ): Result<PrecheckDetailResponse> {
        return runCatching {
            val response = api.getPrecheck(
                authorization = "Bearer $accessToken",
                deviceId = deviceId
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true && body.data != null) {
                return@runCatching body.data
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "사전 점검 조회 요청에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    override suspend fun updateDeviceStatus(
        accessToken: String,
        deviceId: Int,
        code: String
    ): Result<Unit> {
        return runCatching {
            val response = api.updateDeviceStatus(
                authorization = "Bearer $accessToken",
                deviceId = deviceId,
                request = DeviceStatusRequest(code = code)
            )

            val body = response.body()
            if (response.isSuccessful && body?.success == true) {
                return@runCatching Unit
            }

            val parsedError = body ?: parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "기기 상태 변경 요청에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    // 시험 시작 이후 연결 생존 신호를 주기적으로 보내기 위한 heartbeat 호출.
    // 서버는 204 No Content 를 반환하므로 본문 없이 HTTP 성공 여부만 확인한다.
    override suspend fun sendHeartbeat(
        accessToken: String,
        deviceId: Int,
    ): Result<Unit> {
        return runCatching {
            val response = api.sendHeartbeat(
                authorization = "Bearer $accessToken",
                deviceId = deviceId,
            )

            if (response.isSuccessful) {
                return@runCatching Unit
            }

            val parsedError = parseErrorBody(response.errorBody()?.string())
            val errorCode = parsedError?.code ?: "NETWORK-001"
            val errorMessage = parsedError?.message ?: "하트비트 전송에 실패했습니다."
            throw EntryAuthException(errorCode = errorCode, message = errorMessage)
        }
    }

    private fun parseErrorBody(rawErrorBody: String?): ApiResponse<Unit>? {
        if (rawErrorBody.isNullOrBlank()) return null

        return runCatching {
            val type = object : TypeToken<ApiResponse<Unit>>() {}.type
            gson.fromJson<ApiResponse<Unit>>(rawErrorBody, type)
        }.getOrNull()
    }
}
