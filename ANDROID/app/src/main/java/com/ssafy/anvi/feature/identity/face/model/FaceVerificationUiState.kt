package com.ssafy.anvi.feature.identity.face.model

enum class FaceVerificationStatus {
    READY,
    MISMATCH,
}

enum class FaceCaptureResult {
    MISMATCH,
    MATCHED,
}

data class FaceVerificationUiState(
    val status: FaceVerificationStatus = FaceVerificationStatus.READY,
    val name: String = "Hong Gil Dong",
    val birthDate: String = "990101",
)
