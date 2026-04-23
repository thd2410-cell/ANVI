package com.ssafy.anvi.core.device

enum class DeviceCheckStatus {
    Suitable,
    Unsuitable
}

enum class DeviceCheckType {
    Battery,
    Network,
    Storage,
    Microphone,
    Bluetooth
}

data class DeviceCheckItem(
    val type: DeviceCheckType,
    val title: String,
    val status: DeviceCheckStatus,
    val summary: String,
    val detail: String
)

data class DeviceCheckResult(
    val items: List<DeviceCheckItem>
) {
    val isComplete: Boolean = items.all { it.status == DeviceCheckStatus.Suitable }
}
