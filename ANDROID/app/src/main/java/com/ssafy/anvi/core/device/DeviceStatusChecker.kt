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
                checkMicrophone(),
                checkBluetooth()
            )
        )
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

        return DeviceCheckItem(
            type = DeviceCheckType.Battery,
            title = "배터리",
            status = DeviceCheckStatus.Suitable,
            summary = "충전량 $percentText / 100%",
            detail = if (isCharging) {
                if ((percent ?: 100) < RECOMMENDED_BATTERY_PERCENT) {
                    "충전기를 연결한 상태에서 배터리 50% 이상을 권장합니다."
                } else {
                    "충전기 연결로 권장 충전량을 만족합니다."
                }
            } else {
                "남은 시간이 짧더라도 현재는 배터리를 적합으로 처리합니다."
            }
        )
    }

    private fun checkNetwork(): DeviceCheckItem {
        val connectivityManager = context.getSystemService(ConnectivityManager::class.java)
        val network = connectivityManager.activeNetwork
        val capabilities = network?.let(connectivityManager::getNetworkCapabilities)
        val hasInternet = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
        val isValidated = capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED) == true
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
                "불안정한 네트워크는 접속 오류가 발생할 수 있습니다."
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
            summary = "사용 가능: ${String.format("%.1f", availableGb)}GB",
            detail = if (suitable) {
                "충분한 저장 공간이 확보되었습니다."
            } else {
                "최소 4GB 이상의 여유 공간을 확보해 주세요."
            }
        )
    }

    private fun checkMicrophone(): DeviceCheckItem {
        val packageManager = context.packageManager
        val hasMicrophoneFeature = packageManager.hasSystemFeature(PackageManager.FEATURE_MICROPHONE)
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val audioManager = context.getSystemService(AudioManager::class.java)
        val inputDevices = audioManager.getDevices(AudioManager.GET_DEVICES_INPUTS)
        val hasInputDevice = inputDevices.any { it.isMicrophoneInput() }
        val suitable = hasMicrophoneFeature && hasPermission && hasInputDevice

        return DeviceCheckItem(
            type = DeviceCheckType.Microphone,
            title = "사운드",
            status = if (suitable) DeviceCheckStatus.Suitable else DeviceCheckStatus.Unsuitable,
            summary = when {
                suitable -> "마이크 정상 작동 중"
                !hasPermission -> "마이크 권한 필요"
                !hasMicrophoneFeature -> "마이크 기능 없음"
                else -> "마이크 입력 장치 없음"
            },
            detail = if (suitable) {
                "음성 입력 장치와 권한이 확인되었습니다."
            } else {
                "오디오 입력에 문제가 있으면 감독이 어렵습니다."
            }
        )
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

    private fun AudioDeviceInfo.isMicrophoneInput(): Boolean {
        return type == AudioDeviceInfo.TYPE_BUILTIN_MIC ||
            type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
            type == AudioDeviceInfo.TYPE_USB_HEADSET ||
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO
    }

    private fun AudioDeviceInfo.isBluetoothDevice(): Boolean {
        return type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
            type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
            (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                type == AudioDeviceInfo.TYPE_BLE_HEADSET)
    }

    private companion object {
        const val RECOMMENDED_BATTERY_PERCENT = 50
        const val BYTES_PER_GB = 1024.0 * 1024.0 * 1024.0
        const val MIN_STORAGE_BYTES = 4L * 1024L * 1024L * 1024L
    }
}
