package com.ssafy.anvi.feature.entry.data.repository

import com.google.gson.Gson
import com.google.gson.reflect.TypeToken
import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.core.network.NetworkClient
import com.ssafy.anvi.feature.entry.data.dto.BatteryPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterResponse
import com.ssafy.anvi.feature.entry.data.dto.IdentityPrecheckRequest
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

    private fun parseErrorBody(rawErrorBody: String?): ApiResponse<Unit>? {
        if (rawErrorBody.isNullOrBlank()) return null

        return runCatching {
            val type = object : TypeToken<ApiResponse<Unit>>() {}.type
            gson.fromJson<ApiResponse<Unit>>(rawErrorBody, type)
        }.getOrNull()
    }
}
