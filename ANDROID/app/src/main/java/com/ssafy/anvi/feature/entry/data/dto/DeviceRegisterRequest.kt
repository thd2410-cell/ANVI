package com.ssafy.anvi.feature.entry.data.dto

data class DeviceRegisterRequest(
    val deviceModel: String,
    val osVersion: String,
    val appVersion: String,
    val deviceInfo: Map<String, Any>
)
