package com.ssafy.anvi.feature.entry.data.dto

data class BatteryPrecheckRequest(
    val batteryOptimizationOff: Boolean,
    val deviceStatus: Map<String, Any>
)
