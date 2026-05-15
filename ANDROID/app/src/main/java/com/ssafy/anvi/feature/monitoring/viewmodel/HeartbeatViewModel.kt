package com.ssafy.anvi.feature.monitoring.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepository
import com.ssafy.anvi.feature.entry.data.repository.DevicePrecheckRepositoryImpl
import com.ssafy.anvi.feature.monitoring.model.HeartbeatUiState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class HeartbeatViewModel(
    private val repository: DevicePrecheckRepository = DevicePrecheckRepositoryImpl(),
) : ViewModel() {
    private val _uiState = MutableStateFlow(HeartbeatUiState())
    val uiState: StateFlow<HeartbeatUiState> = _uiState.asStateFlow()

    private var heartbeatJob: Job? = null

    /**
     * 시험 진행 중 연결 생존 신호 루프.
     *
     * 기능 파트:
     * 1. 중복 시작 방지
     * 2. 시작 직후 1회 즉시 전송
     * 3. 이후 intervalMs 주기로 반복 전송
     */
    fun startHeartbeat(
        accessToken: String,
        deviceId: Int,
        intervalMs: Long = 30_000L,
    ) {
        if (heartbeatJob?.isActive == true) return

        heartbeatJob = viewModelScope.launch {
            _uiState.update { it.copy(isRunning = true, errorMessage = null) }

            while (isActive) {
                repository.sendHeartbeat(
                    accessToken = accessToken,
                    deviceId = deviceId,
                ).onSuccess {
                    _uiState.update {
                        it.copy(
                            isRunning = true,
                            lastSentAtMillis = System.currentTimeMillis(),
                            errorMessage = null,
                        )
                    }
                }.onFailure { throwable ->
                    _uiState.update {
                        it.copy(
                            isRunning = true,
                            errorMessage = throwable.message ?: "하트비트 전송에 실패했습니다.",
                        )
                    }
                }

                delay(intervalMs)
            }
        }
    }

    /**
     * 시험 종료/취소/홈 초기화 시 heartbeat 루프 정리.
     */
    fun stopHeartbeat() {
        heartbeatJob?.cancel()
        heartbeatJob = null
        _uiState.update { it.copy(isRunning = false) }
    }

    fun clearError() {
        _uiState.update { it.copy(errorMessage = null) }
    }

    override fun onCleared() {
        stopHeartbeat()
        super.onCleared()
    }
}
