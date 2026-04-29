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

enum class IdentityTestMode {
    OCR_ONLY,    // ML Kit OCR + Regex
    VLM_ONLY,    // Image -> Gemma (Direct)
    OCR_VLM_MIX  // Image -> OCR Text -> Gemma (Current)
}

data class IdentityUiState(
    val guideStatus: GuideStatus = GuideStatus.READY,
    val guideText: String = "신분증을 가이드 라인에 맞춰주세요",
    val isRefreshing: Boolean = false,
    val isOcrConfirmed: Boolean = false,
    val isFacePhotoDetected: Boolean = false, // 신분증 내 얼굴 인식 성공 여부
    val ocrName: String = "김싸피",
    val ocrResidentIdMasked: String = "990101",
    val testMode: IdentityTestMode = IdentityTestMode.OCR_VLM_MIX,
    val latencyMs: Long = 0,
    val isProcessing: Boolean = false,
)
