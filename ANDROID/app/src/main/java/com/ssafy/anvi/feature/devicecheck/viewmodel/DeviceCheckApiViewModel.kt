package com.ssafy.anvi.feature.devicecheck.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.device.DeviceCheckResult
import com.ssafy.anvi.feature.devicecheck.model.DeviceCheckApiUiState
import com.ssafy.anvi.feature.devicecheck.util.DeviceCheckPrecheckMapper
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepository
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepositoryImpl
import com.ssafy.anvi.feature.entry.data.session.ExamEntrySessionStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class DeviceCheckApiViewModel(
    private val repository: DevicePrecheckRepository = DevicePrecheckRepositoryImpl()
) : ViewModel() {

    private val _uiState = MutableStateFlow(DeviceCheckApiUiState())
    val uiState: StateFlow<DeviceCheckApiUiState> = _uiState.asStateFlow()

    fun ensureDeviceRegistered(
        accessToken: String,
        deviceModel: String,
        osVersion: String,
        appVersion: String,
        deviceInfo: Map<String, Any>
    ) {
        val currentSession = ExamEntrySessionStore.session.value
        if (_uiState.value.isRegistering || currentSession?.deviceId != null) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isRegistering = true,
                    errorMessage = null
                )
            }

            repository.registerDevice(
                accessToken = accessToken,
                deviceModel = deviceModel,
                osVersion = osVersion,
                appVersion = appVersion,
                deviceInfo = deviceInfo
            ).onSuccess { response ->
                ExamEntrySessionStore.updateDeviceRegistration(
                    deviceId = response.deviceId,
                    precheckId = response.precheckId
                )
                _uiState.update {
                    it.copy(
                        isRegistering = false,
                    errorMessage = null,
                    isSavingBatteryPrecheck = false,
                    isRegistered = true
                )
            }
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isRegistering = false,
                        errorMessage = throwable.message ?: "기기 등록에 실패했습니다.",
                        isRegistered = false
                    )
                }
            }
        }
    }

    fun saveBatteryPrecheck(
        accessToken: String,
        deviceId: Int,
        result: DeviceCheckResult,
        onSuccess: () -> Unit
    ) {
        if (_uiState.value.isSavingBatteryPrecheck) return

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    isSavingBatteryPrecheck = true,
                    errorMessage = null,
                    isBatteryPrecheckSaved = false
                )
            }

            repository.saveBatteryPrecheck(
                accessToken = accessToken,
                deviceId = deviceId,
                batteryOptimizationOff = true,
                deviceStatus = DeviceCheckPrecheckMapper.toDeviceStatus(result)
            ).onSuccess {
                _uiState.update {
                    it.copy(
                        isSavingBatteryPrecheck = false,
                        errorMessage = null,
                        isBatteryPrecheckSaved = true
                    )
                }
                onSuccess()
            }.onFailure { throwable ->
                _uiState.update {
                    it.copy(
                        isSavingBatteryPrecheck = false,
                        errorMessage = throwable.message ?: "기기 상태 저장에 실패했습니다.",
                        isBatteryPrecheckSaved = false
                    )
                }
            }
        }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }
}
