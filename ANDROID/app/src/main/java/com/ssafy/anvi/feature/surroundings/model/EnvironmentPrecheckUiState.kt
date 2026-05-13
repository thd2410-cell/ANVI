package com.ssafy.anvi.feature.surroundings.model

// 환경 점검 결과 저장 요청 진행 상태.
data class EnvironmentPrecheckUiState(
    val isSaving: Boolean = false,
    val isVerified: Boolean = false,
    val errorMessage: String? = null,
)
