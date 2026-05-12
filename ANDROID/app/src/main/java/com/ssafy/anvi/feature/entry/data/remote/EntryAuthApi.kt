package com.ssafy.anvi.feature.entry.data.remote

import com.ssafy.anvi.core.network.ApiResponse
import com.ssafy.anvi.feature.entry.data.dto.EntryAuthLoginRequest
import com.ssafy.anvi.feature.entry.data.dto.EntryAuthLoginResponse
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST
import retrofit2.http.Path

// 시험 입장 로그인 엔드포인트를 정의하는 retrofit 인터페이스.
interface EntryAuthApi {

    // accessUrl path variable 과 pin body를 이용해 응시자 로그인 요청.
    @POST("api/v1/app/auth/{accessUrl}/login")
    suspend fun login(
        @Path("accessUrl") accessUrl: String,
        @Body request: EntryAuthLoginRequest
    ): Response<ApiResponse<EntryAuthLoginResponse>>
}
