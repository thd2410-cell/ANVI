package com.ssafy.anvi.core.network

// 백엔드 공토 응답 래퍼 형식에 맞춰 안드로이드가 파싱할 모델.
data class ApiResponse<T>(
    val success: Boolean,
    val code: String,
    val message: String,
    val data: T?,
    val errors: List<FieldErrorDetail>?
) {
    data class FieldErrorDetail(

        // 검증 실패 시 어떤 필드에서 오류가 났는지 받기.
        val field: String,
        val rejectedValue: Any?,
        val reason: String
    )
}
