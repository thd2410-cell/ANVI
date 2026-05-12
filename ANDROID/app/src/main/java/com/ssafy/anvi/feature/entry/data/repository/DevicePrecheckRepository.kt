package com.ssafy.anvi.feature.entry.data.repository

import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterResponse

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

    // identity precheck 저장 후 서버가 판정한 identityverified 결과만 프론트에서 사용하낟.
    suspend fun saveIdentityPrecheck(
        accessToken: String,
        deviceId: Int,
        extractedName: String
    ): Result<Boolean>
}
