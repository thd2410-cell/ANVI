package com.ssafy.anvi.feature.monitoring.data.remote

import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.feature.monitoring.data.dto.DetectionLogResponseDto
import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Header
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part

// 부정행위 감지 evidence 1건을 서버로 업로드하는 retrofit 인터페이스.
// data part 는 application/json 으로 직렬화된 DetectionLogRequestDto, image 는 선택적 jpeg.
interface DetectionLogApi {

    @Multipart
    @POST("api/v1/app/detection-logs")
    suspend fun submit(
        @Header("Authorization") authorization: String,
        @Part("data") data: RequestBody,
        @Part image: MultipartBody.Part?,
    ): Response<ApiResponse<DetectionLogResponseDto>>
}
