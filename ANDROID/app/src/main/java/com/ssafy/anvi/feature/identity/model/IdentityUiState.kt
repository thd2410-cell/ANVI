package com.ssafy.anvi.feature.identity.model

enum class GuideStatus {
    READY,
    DETECTING,
    TOO_FAR,
    TOO_CLOSE,
    TILTED,
    DARK,
    NOT_FOUND,
}

data class IdentityUiState(
    val guideStatus: GuideStatus = GuideStatus.READY,
    val guideText: String = "신분증을 가이드 라인에 맞춰주세요",
    val isRefreshing: Boolean = false,
    val isOcrConfirmed: Boolean = false,
    val ocrName: String = "홍길동",
    val ocrResidentIdMasked: String = "990101",
)
