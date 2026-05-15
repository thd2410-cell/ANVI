package com.ssafy.anvi.feature.entry.data.repository

import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterResponse
import com.ssafy.anvi.feature.entry.data.dto.PrecheckDetailResponse

interface DevicePrecheckRepository {
    suspend fun registerDevice(
        accessToken: String,
        deviceModel: String,
        osVersion: String,
        appVersion: String,
        deviceInfo: Map<String, Any>
    ): Result<DeviceRegisterResponse>

    suspend fun saveBatteryPrecheck(
        accessToken: String,
        deviceId: Int,
        batteryOptimizationOff: Boolean,
        deviceStatus: Map<String, Any>
    ): Result<Unit>

    // identity precheck 저장 후 서버가 판정한 identityVerified 결과만 프론트에서 사용한다.
    suspend fun saveIdentityPrecheck(
        accessToken: String,
        deviceId: Int,
        extractedName: String
    ): Result<Boolean>

    // 환경 촬영 통과 결과를 서버에 저장한다. 통과한 경우에만 호출되며 항상 true 가 전송된다.
    suspend fun saveEnvironmentPrecheck(
        accessToken: String,
        deviceId: Int,
        environmentVerified: Boolean
    ): Result<Unit>

    // 카메라 위치 점검 통과 결과를 서버에 저장한다. AI 3단계 판정 통과 후에만 호출되며 항상 true.
    suspend fun saveCameraPrecheck(
        accessToken: String,
        deviceId: Int,
        cameraPositionVerified: Boolean
    ): Result<Unit>

    // TFLite 초기화가 끝난 직후 실제 사용된 delegate 를 서버에 알린다.
    // delegate 는 "NPU" / "GPU" / "CPU" 중 하나. 그 외는 BE 가 400 으로 거부한다.
    suspend fun updateAiDelegate(
        accessToken: String,
        deviceId: Int,
        aiDelegate: String
    ): Result<Unit>

    // 홈/재실행 시 이어하기 가능 여부를 판단하기 위한 사전점검 결과 조회.
    suspend fun getPrecheck(
        accessToken: String,
        deviceId: Int
    ): Result<PrecheckDetailResponse>

    suspend fun updateDeviceStatus(
        accessToken: String,
        deviceId: Int,
        code: String
    ): Result<Unit>

    suspend fun sendHeartbeat(
        accessToken: String,
        deviceId: Int,
    ): Result<Unit>
}
