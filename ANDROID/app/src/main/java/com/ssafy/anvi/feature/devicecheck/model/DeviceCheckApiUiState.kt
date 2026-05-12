package com.ssafy.anvi.feature.devicecheck.model

data class DeviceCheckApiUiState(
    val isRegistering: Boolean = false,
    val isSavingBatteryPrecheck: Boolean = false,
    val errorMessage: String? = null,
    val isRegistered: Boolean = false,
    val isBatteryPrecheckSaved: Boolean = false
)
