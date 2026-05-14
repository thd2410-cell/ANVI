package com.ssafy.anvi.feature.entry.model

// 시험 입장 로그인 화면에서 사용하는 UI 상태.
data class ExamEntryLoginUiState(
    val isLoading: Boolean = false,
    val errorCode: String? = null,
    val errorMessage: String? = null,
    val session: ExamEntrySession? = null,
) {

    // 세션 존재를 로그인 성공 상태로 간주한다.
    val isLoggedIn: Boolean
        get() = session != null
}
