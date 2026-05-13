package com.ssafy.anvi.feature.entry.data.remote

import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.feature.entry.data.dto.BatteryPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.CameraPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterResponse
import com.ssafy.anvi.feature.entry.data.dto.EnvironmentPrecheckRequest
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

    // 360도 환경 촬영 결과를 서버에 저장한다. 클라이언트가 위반 0장으로 통과 판정한 경우에만 호출된다.
    @PATCH("api/v1/app/devices/{deviceId}/precheck/environment")
    suspend fun saveEnvironmentPrecheck(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: Int,
        @Body request: EnvironmentPrecheckRequest
    ): Response<ApiResponse<Unit>>

    // 카메라 위치 점검 결과를 서버에 저장한다. AI 3단계 판정 모두 통과 후 완료 버튼 클릭 시에만 호출된다.
    @PATCH("api/v1/app/devices/{deviceId}/precheck/camera")
    suspend fun saveCameraPrecheck(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: Int,
        @Body request: CameraPrecheckRequest
    ): Response<ApiResponse<Unit>>
}
