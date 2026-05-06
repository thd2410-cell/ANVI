package com.ssafy.anvi.feature.identity.model

enum class FaceVerificationStatus {
    READY,
    ANALYZING,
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
    val acceptedFrames: Int = 0,
    val targetFrames: Int = 5,
    val passingFrames: Int = 0,
    val medianScore: Float = 0f,
    val minScore: Float = 0f,
    val stdScore: Float = 0f,
    val faceAreaRatio: Float = 0f,
    val rejectReason: String? = null,
    val isReferenceReady: Boolean = false,
    val referenceFailureReason: String? = null,
    val blinkCount: Int = 0,
    val blinkRequired: Int = 1,
    val blinkSatisfied: Boolean = false,
)
