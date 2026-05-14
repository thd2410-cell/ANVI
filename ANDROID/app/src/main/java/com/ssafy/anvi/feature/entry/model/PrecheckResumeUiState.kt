package com.ssafy.anvi.feature.entry.model

import com.ssafy.anvi.feature.entry.data.dto.PrecheckDetailResponse

// 시험 입장 이어하기 가능 여부를 판단하기 위한 사전점검 조회 상태.
data class PrecheckResumeUiState(
    val isLoading: Boolean = false,
    val precheckDetail: PrecheckDetailResponse? = null,
    val isResumeAvailable: Boolean = false,
    val shouldResetSession: Boolean = false,
    val errorMessage: String? = null,
)
