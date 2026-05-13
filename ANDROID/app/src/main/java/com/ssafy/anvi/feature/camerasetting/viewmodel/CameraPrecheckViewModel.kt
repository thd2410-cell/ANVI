package com.ssafy.anvi.feature.camerasetting.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.camerasetting.model.CameraPrecheckUiState
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepository
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepositoryImpl
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

// 시험 입장 플로우에서 카메라 위치 점검 통과 결과를 camera precheck API 로 저장한다.
// AI 판정/UI 는 CameraSettingViewModel 책임이고, 네트워크 저장만 본 VM 이 담당한다.
class CameraPrecheckViewModel(
    private val repository: DevicePrecheckRepository = DevicePrecheckRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(CameraPrecheckUiState())
    val uiState: StateFlow<CameraPrecheckUiState> = _uiState.asStateFlow()

    // 카메라 위치 점검 통과 결과를 서버에 저장하고 성공 시 다음 단계로 진행.
    // AI 3단계 판정이 모두 통과한 상황에서만 호출되므로 cameraPositionVerified 는 항상 true.
    fun saveCameraPrecheck(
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

            repository.saveCameraPrecheck(
                accessToken = accessToken,
                deviceId = deviceId,
                cameraPositionVerified = true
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
                        errorMessage = throwable.message ?: "카메라 위치 점검 저장 요청에 실패했습니다."
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
