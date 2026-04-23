package com.ssafy.anvi.feature.identity.vm

import androidx.lifecycle.ViewModel
import com.ssafy.anvi.feature.identity.model.GuideStatus
import com.ssafy.anvi.feature.identity.model.IdentityUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class IdentityVerificationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(IdentityUiState())
    val uiState: StateFlow<IdentityUiState> = _uiState.asStateFlow()

    fun refreshGuide() {
        _uiState.value = _uiState.value.copy(isRefreshing = true)
        _uiState.value = _uiState.value.copy(isRefreshing = false)
    }

    fun setGuideStatus(status: GuideStatus) {
        _uiState.value = _uiState.value.copy(
            guideStatus = status,
            guideText = status.toGuideMessage(),
        )
    }

    fun mockConfirmOcr() {
        _uiState.value = _uiState.value.copy(
            isOcrConfirmed = true,
            ocrName = "홍길동",
            ocrResidentIdMasked = "990101",
        )
    }

    fun resetOcr() {
        _uiState.value = _uiState.value.copy(isOcrConfirmed = false)
    }
}

private fun GuideStatus.toGuideMessage(): String {
    return when (this) {
        GuideStatus.READY -> "신분증을 가이드 라인에 맞춰주세요"
        GuideStatus.DETECTING -> "신분증 판독중입니다..."
        GuideStatus.TOO_FAR -> "신분증을 더 가까이 가져와 주세요"
        GuideStatus.TOO_CLOSE -> "신분증을 조금 멀리 떨어뜨려 주세요"
        GuideStatus.TILTED -> "신분증 각도를 수평으로 맞춰주세요"
        GuideStatus.DARK -> "밝은 곳에서 다시 시도해주세요"
        GuideStatus.NOT_FOUND -> "가이드 라인 안에 신분증을 넣어주세요"
    }
}
