package com.ssafy.anvi.feature.identity.model

// OCR 결과 확인 후 identity precheck 저장 요청의 진행 상태를 관리한다
data class IdentityPrecheckUiState(
    val isSaving: Boolean = false,
    val isVerified: Boolean = false,
    val errorMessage: String? = null,
)
