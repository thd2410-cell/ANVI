package com.ssafy.anvi.feature.surroundings.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepository
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepositoryImpl
import com.ssafy.anvi.feature.surroundings.model.EnvironmentPrecheckUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// 시험 입장 플로우에서 환경 촬영 통과 결과를 environment precheck API 로 저장한다.
// 캡처/분석은 EnvironmentScanViewModel 책임이고, 네트워크 저장만 본 VM 이 담당한다.
class EnvironmentPrecheckViewModel(
    private val repository: DevicePrecheckRepository = DevicePrecheckRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(EnvironmentPrecheckUiState())
    val uiState: StateFlow<EnvironmentPrecheckUiState> = _uiState.asStateFlow()

    // 환경 통과 결과를 서버에 저장하고 성공 시 다음 단계로 진행.
    // 위반 시에는 재촬영을 강제하므로 호출 시점에 environmentVerified 는 항상 true.
    fun saveEnvironmentPrecheck(
        accessToken: String,
        deviceId: Int,
        onVerified: () -> Unit = {}
    ) {
        if (_uiState.value.isSaving) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSaving = true,
                    isVerified = false,
                    errorMessage = null
                )
            }

            repository.saveEnvironmentPrecheck(
                accessToken = accessToken,
                deviceId = deviceId,
                environmentVerified = true
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isVerified = true,
                        errorMessage = null
                    )
                }
                onVerified()
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isVerified = false,
                        errorMessage = throwable.message ?: "환경 점검 저장 요청에 실패했습니다."
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
