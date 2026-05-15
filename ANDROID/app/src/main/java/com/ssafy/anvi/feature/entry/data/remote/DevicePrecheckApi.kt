package com.ssafy.anvi.feature.entry.data.remote

import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.feature.entry.data.dto.AiDelegateRequest
import com.ssafy.anvi.feature.entry.data.dto.AiDelegateResponse
import com.ssafy.anvi.feature.entry.data.dto.BatteryPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.CameraPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceRegisterResponse
import com.ssafy.anvi.feature.entry.data.dto.DeviceStatusRequest
import com.ssafy.anvi.feature.entry.data.dto.DeviceStatusResponse
import com.ssafy.anvi.feature.entry.data.dto.EnvironmentPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.IdentityPrecheckRequest
import com.ssafy.anvi.feature.entry.data.dto.PrecheckDetailResponse
import com.ssafy.anvi.feature.entry.data.dto.PrecheckStepResultResponse
import retrofit2.http.GET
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

    // OCR 결과 이름을 서버로 보내고, 서버가 응시자 이름과 비교한 본인 확인 결과를 반환한다.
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

    // TFLite delegate 초기화 후 실제 선택된 추론 자원(NPU/GPU/CPU)을 서버에 알린다.
    // 서버가 허용값 외에는 400 을 반환하므로 클라이언트도 동일 enum 만 보낼 것.
    @PATCH("api/v1/app/devices/{deviceId}/ai-delegate")
    suspend fun updateAiDelegate(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: Int,
        @Body request: AiDelegateRequest
    ): Response<ApiResponse<AiDelegateResponse>>

    // 시험 입장 복구 가능 여부를 판단하기 위해 서버에 저장된 사전점검 전체 결과를 조회한다.
    @GET("api/v1/app/devices/{deviceId}/precheck")
    suspend fun getPrecheck(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: Int,
    ): Response<ApiResponse<PrecheckDetailResponse>>

    @POST("api/v1/app/devices/{deviceId}/status")
    suspend fun updateDeviceStatus(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: Int,
        @Body request: DeviceStatusRequest,
    ): Response<ApiResponse<DeviceStatusResponse>>

    @POST("api/v1/app/devices/{deviceId}/heartbeat")
    suspend fun sendHeartbeat(
        @Header("Authorization") authorization: String,
        @Path("deviceId") deviceId: Int,
    ): Response<Unit>
}
