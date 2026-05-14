package com.ssafy.anvi.feature.entry.model

data class DeviceStatusUiState(
    val isSending: Boolean = false,
    val lastSentCode: String? = null,
    val errorMessage: String? = null,
)
