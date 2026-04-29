package com.ssafy.anvi.feature.identity.ocr.model

data class OcrResultUiState(
    val name: String = "홍길동",
    val residentIdMasked: String = "990101",
    val isCaptured: Boolean = true,
    val latencyMs: Long = 0,
)
