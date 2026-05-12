package com.ssafy.anvi.feature.entry.model

// 로그인 성공 후 시험 입장 플로우에서 메모리 유지할 세션 정보.
data class ExamEntrySession(
    val accessToken: String = "",
    val examineeId: Int = -1,
    val examId: Int = -1,
    val examTitle: String = "",
    val scheduledStart: String = "",
    val scheduledEnd: String = "",
    val deviceId: Int? = null,
    val precheckId: Int? = null
)
