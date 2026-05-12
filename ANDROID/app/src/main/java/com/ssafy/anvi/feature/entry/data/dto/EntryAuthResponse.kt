package com.ssafy.anvi.feature.entry.data.dto

// 시험 입장 로그인 성공 시 data 필드에 담겨 내려오는 응답 모델.
data class EntryAuthLoginResponse(
    val accessToken: String,
    val examineeId: Int,
    val examId: Int,
    val examTitle: String,
    val scheduledStart: String,
    val scheduledEnd: String
)
