package com.ssafy.anvi.feature.monitoring.model

data class HeartbeatUiState(
    val isRunning: Boolean = false,
    val lastSentAtMillis: Long? = null,
    val errorMessage: String? = null,
)
