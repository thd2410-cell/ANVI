package com.ssafy.anvi.feature.identity.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepository
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepositoryImpl
import com.ssafy.anvi.feature.identity.model.IdentityPrecheckUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// 시험 입장 플로우에서 OCR 결과 이름을 idenetity precheck API 로 보내고 결과를 관리.
class IdentityPrecheckViewModel(
    private val repository: DevicePrecheckRepository = DevicePrecheckRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(IdentityPrecheckUiState())
    val uiState: StateFlow<IdentityPrecheckUiState> = _uiState.asStateFlow()

    //  OCR 이름을 identity precheck API로 저장하고, 서버의
    //  identityVerified 판정에 따라 다음 단계를 허용한다
    fun saveIdentityPrecheck(
        accessToken: String,
        deviceId: Int,
        extractedName: String,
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

            repository.saveIdentityPrecheck(
                accessToken = accessToken,
                deviceId = deviceId,
                extractedName = extractedName
            ).onSuccess { verified ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isVerified = verified,
                        errorMessage = if (verified) {
                            null

                            // 신분증 인식 실패시.
                        } else {
                            "응시자 정보와 일치하지 않습니다. 신분증을 다시 촬영해주세요."
                        }
                    )
                }

                if (verified) {
                    onVerified()
                }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSaving = false,
                        isVerified = false,
                        errorMessage = throwable.message ?: "본인 확인 요청에 실패했습니다."
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    fun showError(message: String) {
        _uiState.update {
            it.copy(
                isSaving = false,
                isVerified = false,
                errorMessage = message
            )
        }
    }
}
