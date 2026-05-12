package com.ssafy.anvi.feature.entry.model

// 시험 입장 로그인 화면에서의 UI 상태.
data class ExamEntryLoginUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val session: ExamEntrySession? = null
) {

    // 세션 존재시 로그인 성공 상태로 간주.
    val isLoggedIn: Boolean
        get() = session != null
}
