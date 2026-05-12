package com.ssafy.anvi.core.network

import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

// 앱 전역에서 재사용할 retrofit/OkHttp 클라이언트를 생성.
object NetworkClient {

    // 개발 중 요청/응답 본문 까지 확인하기 위한 HTTP 로깅 인터셉터.
    private val loggingInterceptor: HttpLoggingInterceptor by lazy {

        HttpLoggingInterceptor().apply {
            level = HttpLoggingInterceptor.Level.BODY
        }
    }

    // 공통 네트워크 설정을 적용한 OkHttpClient.
    private val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .addInterceptor(loggingInterceptor)
            .build()
    }

    // 공통 baseUrl과 Json 변환기를 적용한 retrofit 인스턴스다.
    val retrofit: Retrofit by lazy {
        Retrofit.Builder()
            .baseUrl(NetworkConfig.BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
    }
}
