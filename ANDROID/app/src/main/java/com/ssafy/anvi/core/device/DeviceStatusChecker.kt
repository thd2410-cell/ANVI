package com.ssafy.anvi.core.device

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt

class DeviceStatusChecker(
    private val context: Context
) {
    fun check(): DeviceCheckResult {
        return DeviceCheckResult(
            items = listOf(
                checkBattery(),
                checkNetwork(),
                checkStorage(),
                checkSoundMode(),
                checkBluetooth(),
            )
        )
    }

    fun missingPermissionsForUnsuitableItems(result: DeviceCheckResult?): Array<String> {
        if (result == null) return emptyArray()

        return result.items
            .asSequence()
            .filter { it.status == DeviceCheckStatus.Unsuitable }
            .flatMap { item -> missingPermissionsFor(item.type).asSequence() }
            .distinct()
            .toList()
            .toTypedArray()
    }

    private fun checkBattery(): DeviceCheckItem {
        val batteryIntent = context.registerReceiver(
            null,
            IntentFilter(Intent.ACTION_BATTERY_CHANGED)
        )
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val percent = if (level >= 0 && scale > 0) {
            (level * 100f / scale).roundToInt()
        } else {
            null
        }
        val plugged = batteryIntent?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = plugged != 0 ||
            status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL
        val percentText = percent?.let { "$it%" } ?: "확인 불가"
        val isSuitable = isCharging || (percent ?: 0) >= RECOMMENDED_BATTERY_PERCENT

        return DeviceCheckItem(
            type = DeviceCheckType.Battery,
            title = "배터리",
            status = if (isSuitable) DeviceCheckStatus.Suitable else DeviceCheckStatus.Unsuitable,
            summary = "충전량 $percentText / 100%",
            detail = when {
                isCharging -> "충전기가 연결되어 있어 적합합니다."
                (percent ?: 0) < RECOMMENDED_BATTERY_PERCENT -> "배터리 상태를 80% 이상 유지하길 권장합니다."
                else -> "배터리 상태가 권장 기준 이상입니다."
            }
        )
    }

    private fun checkNetwork(): DeviceCheckItem {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        val network = connectivityManager.activeNetwork
        val capabilities = network?.let(connectivityManager::getNetworkCapabilities)
        val hasInternet =
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isValidated =
            capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
        val transport = when {
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "모바일 데이터"
            capabilities?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "이더넷"
            capabilities != null -> "네트워크"
            else -> "연결 없음"
        }
        val suitable = hasInternet && isValidated

        return DeviceCheckItem(
            type = DeviceCheckType.Network,
            title = "네트워크",
            status = if (suitable) DeviceCheckStatus.Suitable else DeviceCheckStatus.Unsuitable,
            summary = if (suitable) "$transport 연결됨" else "$transport 상태 확인 필요",
            detail = if (suitable) {
                "인터넷 연결이 안정적으로 확인되었습니다."
            } else {
                "불안정한 네트워크는 접속 오류를 유발할 수 있습니다."
            }
        )
    }

    private fun checkStorage(): DeviceCheckItem {
        val statFs = StatFs(Environment.getDataDirectory().absolutePath)
        val availableBytes = statFs.availableBytes
        val availableGb = availableBytes.toDouble() / BYTES_PER_GB
        val suitable = availableBytes >= MIN_STORAGE_BYTES

        return DeviceCheckItem(
            type = DeviceCheckType.Storage,
            title = "저장 공간",
            status = if (suitable) DeviceCheckStatus.Suitable else DeviceCheckStatus.Unsuitable,
            summary = "사용 가능 ${String.format("%.1f", availableGb)}GB",
            detail = if (suitable) {
                "충분한 저장 공간이 확보되었습니다."
            } else {
                "최소 4GB 이상의 여유 저장 공간을 확보해 주세요."
            }
        )
    }

    private fun checkSoundMode(): DeviceCheckItem {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val isSilent = audioManager.ringerMode == AudioManager.RINGER_MODE_SILENT

        return DeviceCheckItem(
            type = DeviceCheckType.Microphone,
            title = "사운드",
            status = if (isSilent) DeviceCheckStatus.Suitable else DeviceCheckStatus.Unsuitable,
            summary = if (isSilent) "무음 모드 설정됨" else "무음 모드 설정 필요",
            detail = if (isSilent) {
                "무음 모드가 설정되어 있어 적합합니다."
            } else {
                "시험 중에는 무음 모드 유지가 필요합니다."
            }
        )
    }

    private fun missingPermissionsFor(type: DeviceCheckType): List<String> {
        return when (type) {
            DeviceCheckType.Bluetooth -> {
                if (
                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.BLUETOOTH_CONNECT
                    ) != PackageManager.PERMISSION_GRANTED
                ) {
                    listOf(Manifest.permission.BLUETOOTH_CONNECT)
                } else {
                    emptyList()
                }
            }

            else -> emptyList()
        }
    }

    @SuppressLint("MissingPermission")
    private fun checkBluetooth(): DeviceCheckItem {
        val audioManager = context.getSystemService(AudioManager::class.java)
        val hasBluetoothAudioDevice = audioManager
            .getDevices(AudioManager.GET_DEVICES_OUTPUTS)
            .any { it.isBluetoothDevice() }
        val hasBluetoothPermission = Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        val bluetoothAdapter = context
            .getSystemService(BluetoothManager::class.java)
            ?.adapter
        val hasConnectedProfile = if (hasBluetoothPermission && bluetoothAdapter != null) {
            bluetoothAdapter.getProfileConnectionState(BluetoothProfile.HEADSET) == BluetoothAdapter.STATE_CONNECTED ||
                bluetoothAdapter.getProfileConnectionState(BluetoothProfile.A2DP) == BluetoothAdapter.STATE_CONNECTED
        } else {
            false
        }
        val hasConnectedBluetoothDevice = hasBluetoothAudioDevice || hasConnectedProfile
        val suitable = !hasConnectedBluetoothDevice

        return DeviceCheckItem(
            type = DeviceCheckType.Bluetooth,
            title = "블루투스",
            status = if (suitable) DeviceCheckStatus.Suitable else DeviceCheckStatus.Unsuitable,
            summary = if (suitable) "연결된 기기 없음" else "블루투스 연결 기기 있음",
            detail = if (suitable) {
                "시험 중 부정행위 방지를 위한 블루투스 상태가 적합합니다."
            } else {
                "시험 중 부정행위 방지를 위해 블루투스 연결 기기를 해제해 주세요."
            }
        )
    }

    private fun AudioDeviceInfo.isBluetoothDevice(): Boolean {
        return type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                type == AudioDeviceInfo.TYPE_BLE_HEADSET)
    }

    private companion object {
        const val RECOMMENDED_BATTERY_PERCENT = 80
        const val BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0
        const val MIN_STORAGE_BYTES = 4L * 1024L * 1024L * 1024L
    }
}
