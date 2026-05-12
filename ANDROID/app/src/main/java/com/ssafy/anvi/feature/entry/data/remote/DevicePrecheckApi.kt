package com.ssafy.anvi.feature.entry.data.remote

import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.feature.entry.data.dto.BatteryPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterResponse
import com.ssafy.anvi.feature.entry.data.dto.IdentityPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.PrecheckStepResultResponse
import retrofit2.http.PATCH
import retrofit2.http.Path
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.Header
import retrofit2.http.POST

interface DevicePrecheckApi {
    @POST("api/v1/app/devices")
    suspend fun registerDevice(
        @Header("Authorization") authorization: String,
        @Body request: DeviceRegisterRequest
    ): Response<ApiResponse<DeviceRegisterResponse>>

    @PATCH("api/v1/app/devices/{deviceId}/precheck/battery")
    suspend fun saveBatteryPrecheck(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: Int,
        @Body request: BatteryPrecheckRequest
    ): Response<ApiResponse<Unit>>

    // ocr 결과 이름을 서버로 보내고, 서버가 응시자 이름과 비교한 본인 확인 결과를 반환한다.
    @PATCH("api/v1/app/devices/{deviceId}/precheck/identity")
    suspend fun saveIdentityPrecheck(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: Int,
        @Body request: IdentityPrecheckRequest
    ): Response<ApiResponse<PrecheckStepResultResponse>>
}
