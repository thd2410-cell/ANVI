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
    val similarityScore: Float = 0f,
    val name: String = "목업 데이터",
    val birthDate: String = "000000",
)
