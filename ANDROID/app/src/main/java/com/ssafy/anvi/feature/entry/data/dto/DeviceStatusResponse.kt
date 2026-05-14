package com.ssafy.anvi.feature.entry.data.dto

data class DeviceStatusResponse(
    val deviceId: Int? = null,
    val previousCode: String? = null,
    val currentCode: String? = null,
    val changedAt: String? = null,
)
