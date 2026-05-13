package com.ssafy.anvi.feature.camerasetting.model

// 카메라 위치 점검 결과 저장 요청 진행 상태.
data class CameraPrecheckUiState(
    val isSaving: Boolean = false,
    val isVerified: Boolean = false,
    val errorMessage: String? = null,
)
