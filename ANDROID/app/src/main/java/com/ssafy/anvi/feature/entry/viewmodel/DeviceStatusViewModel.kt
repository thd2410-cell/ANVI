package com.ssafy.anvi.feature.entry.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepository
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepositoryImpl
import com.ssafy.anvi.feature.entry.model.DeviceStatusUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeviceStatusViewModel(
    private val repository: DevicePrecheckRepository = DevicePrecheckRepositoryImpl()
) : ViewModel() {
    private val _uiState = MutableStateFlow(DeviceStatusUiState())
    val uiState: StateFlow<DeviceStatusUiState> = _uiState.asStateFlow()

    fun updateDeviceStatus(
        accessToken: String,
        deviceId: Int,
        code: String,
        onSuccess: () -> Unit = {},
    ) {
        if (_uiState.value.isSending) return

        viewModelScope.launch {
            _uiState.update { it.copy(isSending = true, errorMessage = null) }

            repository.updateDeviceStatus(
                accessToken = accessToken,
                deviceId = deviceId,
                code = code,
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        isSending = false,
                        lastSentCode = code,
                        errorMessage = null,
                    )
                }
                onSuccess()
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSending = false,
                        errorMessage = throwable.message ?: "기기 상태 변경 요청에 실패했습니다.",
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
