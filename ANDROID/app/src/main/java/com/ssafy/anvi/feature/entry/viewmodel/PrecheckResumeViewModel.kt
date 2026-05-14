package com.ssafy.anvi.feature.entry.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.entry.data.dto.PrecheckDetailResponse
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepository
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepositoryImpl
import com.ssafy.anvi.feature.entry.data.repository.EntryAuthException
import com.ssafy.anvi.feature.entry.model.PrecheckResumeUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// 시험 입장 세션 복구 시 서버에 저장된 사전점검 4단계 결과를 조회하는 전용 ViewModel.
class PrecheckResumeViewModel(
    private val repository: DevicePrecheckRepository = DevicePrecheckRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(PrecheckResumeUiState())
    val uiState: StateFlow<PrecheckResumeUiState> = _uiState.asStateFlow()

    // 이어하기 버튼 노출 여부와 세션 초기화 여부를 판단하기 위한 사전점검 조회.
    fun getPrecheck(
        accessToken: String,
        deviceId: Int,
        onResumeAvailable: (PrecheckDetailResponse) -> Unit = {},
        onResetRequired: () -> Unit = {},
    ) {
        if (_uiState.value.isLoading) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isLoading = true,
                    errorMessage = null,
                    shouldResetSession = false,
                )
            }

            repository.getPrecheck(
                accessToken = accessToken,
                deviceId = deviceId
            ).onSuccess { detail ->
                val isResumeAvailable = detail.batteryOptimizationOff == true &&
                    detail.identityVerified == true &&
                    detail.environmentVerified == true &&
                    detail.cameraPositionVerified == true

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        precheckDetail = detail,
                        isResumeAvailable = isResumeAvailable,
                        shouldResetSession = !isResumeAvailable,
                        errorMessage = null,
                    )
                }

                if (isResumeAvailable) {
                    onResumeAvailable(detail)
                } else {
                    onResetRequired()
                }
            }.onFailure { throwable ->
                val shouldResetSession = (throwable as? EntryAuthException)?.let { error ->
                    error.errorCode != "NETWORK-001"
                } ?: false

                _uiState.update {
                    it.copy(
                        isLoading = false,
                        precheckDetail = null,
                        isResumeAvailable = false,
                        shouldResetSession = shouldResetSession,
                        errorMessage = throwable.message ?: "사전 점검 상태를 불러오지 못했습니다."
                    )
                }

                if (shouldResetSession) {
                    onResetRequired()
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun resetState() {
        _uiState.value = PrecheckResumeUiState()
    }
}
