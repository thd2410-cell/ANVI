package com.ssafy.anvi.feature.devicecheck.util

import com.ssafy.anvi.core.device.DeviceCheckResult
import com.ssafy.anvi.core.device.DeviceCheckStatus
import com.ssafy.anvi.core.device.DeviceCheckType

object DeviceCheckPrecheckMapper {
    fun toDeviceStatus(result: DeviceCheckResult): Map<String, Any> {
        val itemsByType = result.items.associateBy { it.type }

        fun statusOf(type: DeviceCheckType): String {
            val status = itemsByType[type]?.status ?: DeviceCheckStatus.Unsuitable
            return if (status == DeviceCheckStatus.Suitable) "SUITABLE" else "UNSUITABLE"
        }

        return linkedMapOf(
            "batteryStatus" to statusOf(DeviceCheckType.Battery),
            "networkStatus" to statusOf(DeviceCheckType.Network),
            "storageStatus" to statusOf(DeviceCheckType.Storage),
            "microphoneStatus" to statusOf(DeviceCheckType.Microphone),
            "bluetoothStatus" to statusOf(DeviceCheckType.Bluetooth),
            "allSuitable" to result.isComplete
        )
    }
}
