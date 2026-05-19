package com.ssafy.anvi.feature.surroundings.sensor

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlin.math.abs

/**
 * RotationTracker가 [Flow]로 흘려보내는 회전 상태 스냅샷.
 *
 * @property accumulatedDegrees 시작 시점부터 잠긴 방향으로 누적된 yaw (0 ~ 360)
 * @property direction 첫 의미있는 움직임으로 결정된 회전 방향 (확정 전엔 null)
 * @property angularVelocity 마지막 샘플 기준 |dyaw|/dt (deg/s)
 * @property tooFast 각속도가 [RotationTracker.MAX_ANGULAR_VELOCITY_DEG_S]를 넘은 직후 1초간 true
 * @property reverseWarning 잠긴 방향과 반대로 회전한 누적이 경고 임계를 넘은 상태
 * @property unstable pitch/roll 변화량이 한 샘플 임계를 넘어 기울임이 큰 상태 (시각 경고만, 진행 누적은 차단하지 않음)
 * @property tooQuickWarning 360°를 [RotationTracker.MIN_TOTAL_DURATION_MS] 미만에 끝낸 부정 시도 의심
 * @property isComplete 정상 360° 회전 + 최소 시간 모두 통과
 * @property sensorAvailable TYPE_ROTATION_VECTOR 센서가 기기에 존재하는지 여부
 */
data class RotationState(
    val accumulatedDegrees: Float,
    val direction: Direction?,
    val angularVelocity: Float,
    val tooFast: Boolean,
    val reverseWarning: Boolean,
    val unstable: Boolean,
    val tooQuickWarning: Boolean,
    val isComplete: Boolean,
    val sensorAvailable: Boolean = true,
)

/**
 * 안드로이드 [Sensor.TYPE_ROTATION_VECTOR] 를 구독해 사용자의 360° 회전 진행을
 * 실시간으로 추적하는 도메인 클래스.
 *
 * **동작 방식**
 * 1. SensorManager로부터 회전 벡터를 받아 yaw(azimuth)를 추출
 * 2. 첫 [MIN_DIRECTION_LOCK_DEG] 이상 회전 시 방향(CW/CCW)을 잠금
 * 3. 잠긴 방향으로의 회전만 누적, 반대 회전은 별도 누적 후 임계 초과 시 리셋
 * 4. pitch/roll 큰 흔들림은 [unstable] 신호로만 표시 (진행은 계속)
 * 5. 누적 360° + 최소 [MIN_TOTAL_DURATION_MS] 경과 시 [RotationState.isComplete]=true
 *
 * 손목으로 핸드폰만 빠르게 돌리는 부정 시도는 최소 시간 강제와 방향 락,
 * 역회전 리셋의 조합으로 방어한다. 완전한 차단은 어렵고 후속 AI 분석에서 보완.
 */
class RotationTracker(context: Context) {

    private val sensorManager =
        context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private val rotationSensor: Sensor? =
        sensorManager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)

    fun isSensorAvailable(): Boolean = rotationSensor != null

    fun stream(): Flow<RotationState> = callbackFlow {
        if (rotationSensor == null) {
            trySend(
                RotationState(
                    accumulatedDegrees = 0f,
                    direction = null,
                    angularVelocity = 0f,
                    tooFast = false,
                    reverseWarning = false,
                    unstable = false,
                    tooQuickWarning = false,
                    isComplete = false,
                    sensorAvailable = false,
                )
            )
            awaitClose { }
            return@callbackFlow
        }

        val rotationMatrix = FloatArray(9)
        val orientation = FloatArray(3)
        var lastYaw: Float? = null
        var lastPitch: Float? = null
        var lastRoll: Float? = null
        var lastTimestampNs: Long = 0L
        var startTimestampMs: Long = 0L
        var accumulated = 0f
        var reverseAccumulated = 0f
        var lockedDirection: Direction? = null
        var tooFastUntilNs: Long = 0L
        var unstableUntilNs: Long = 0L
        // 방향 잠금 전 누적되는 signed net yaw. 손 떨림은 양/음 상쇄로 0 근처에 머물고
        // 의도적 회전만 한 방향으로 누적되어 MIN_DIRECTION_LOCK_DEG 임계에 도달.
        var pendingNetDeg = 0f

        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type != Sensor.TYPE_ROTATION_VECTOR) return

                SensorManager.getRotationMatrixFromVector(rotationMatrix, event.values)
                SensorManager.getOrientation(rotationMatrix, orientation)
                val yaw = orientation[0]
                val pitch = orientation[1]
                val roll = orientation[2]

                val prevYaw = lastYaw
                val prevPitch = lastPitch
                val prevRoll = lastRoll
                val prevTs = lastTimestampNs
                lastYaw = yaw
                lastPitch = pitch
                lastRoll = roll
                lastTimestampNs = event.timestamp

                if (prevYaw == null || prevPitch == null || prevRoll == null || prevTs == 0L) {
                    return
                }

                // ±π 경계에서 yaw가 점프하는 wrap-around 보정
                // (예: yaw=179° → -179° 변화는 실제로 +2°의 회전임)
                var dYaw = yaw - prevYaw
                if (dYaw > Math.PI) dYaw -= (2 * Math.PI).toFloat()
                if (dYaw < -Math.PI) dYaw += (2 * Math.PI).toFloat()

                val dPitch = abs(pitch - prevPitch)
                val dRoll = abs(roll - prevRoll)
                val dPitchDeg = Math.toDegrees(dPitch.toDouble())
                val dRollDeg = Math.toDegrees(dRoll.toDouble())
                val dDeg = Math.toDegrees(dYaw.toDouble()).toFloat()
                val dtSec = (event.timestamp - prevTs) / 1_000_000_000f
                val angularVelocity = if (dtSec > 0f) abs(dDeg) / dtSec else 0f

                val unstableThisSample =
                    dPitchDeg + dRollDeg > UNSTABLE_TILT_PER_SAMPLE_DEG
                if (unstableThisSample) {
                    unstableUntilNs = event.timestamp + UNSTABLE_HOLD_MS * 1_000_000L
                }
                val unstable = event.timestamp < unstableUntilNs

                // 누적 net yaw 가 임계 도달하면 방향 잠금. per-sample 임계가 아닌 누적 임계라
                // 천천히 회전하는 사용자(<50°/s) 도 충분한 sample 이 모이면 잠기고, 손 떨림은
                // 양/음 상쇄로 누적이 안 쌓이므로 false-lock 도 막힘.
                // 잠긴 시점부터 최소 시간(MIN_TOTAL_DURATION_MS) 검증의 시작 타임스탬프도 기록.
                if (lockedDirection == null) {
                    pendingNetDeg += dDeg
                    if (abs(pendingNetDeg) >= MIN_DIRECTION_LOCK_DEG) {
                        lockedDirection = if (pendingNetDeg < 0f) Direction.CW else Direction.CCW
                        startTimestampMs = System.currentTimeMillis()
                        // 사용자가 잠금 전에 이미 회전한 분량은 인정 — 360° 도달까지의 출발선.
                        accumulated = abs(pendingNetDeg).coerceAtMost(COMPLETION_DEG)
                        pendingNetDeg = 0f
                    } else {
                        return
                    }
                }

                // 잠긴 방향과 같은 부호의 회전이 양수가 되도록 부호 보정
                val expectedSign = if (lockedDirection == Direction.CW) -1f else 1f
                val signedDeg = dDeg * expectedSign

                val tooFast = angularVelocity > MAX_ANGULAR_VELOCITY_DEG_S
                if (tooFast) {
                    tooFastUntilNs = event.timestamp + TOO_FAST_HOLD_MS * 1_000_000L
                }

                // 방향에 따른 누적 처리:
                // - 정방향: accumulated 증가, 누적된 역방향은 절반 속도로 회수 (실수로 살짝 되돌렸다 다시 가는 경우 관용)
                // - 역방향: reverseAccumulated 증가, 90° 이상 누적되면 처음부터 리셋 (앞뒤로 흔들기 부정 시도 차단)
                if (signedDeg > 0f) {
                    accumulated = (accumulated + signedDeg).coerceAtMost(COMPLETION_DEG)
                    reverseAccumulated = (reverseAccumulated - signedDeg / 2f).coerceAtLeast(0f)
                } else if (signedDeg < 0f) {
                    reverseAccumulated += -signedDeg
                    if (reverseAccumulated >= REVERSE_RESET_THRESHOLD_DEG) {
                        accumulated = 0f
                        reverseAccumulated = 0f
                        lockedDirection = null
                        startTimestampMs = 0L
                        pendingNetDeg = 0f
                    }
                }

                val durationMs = if (startTimestampMs == 0L) 0L
                else System.currentTimeMillis() - startTimestampMs
                val reachedFullSweep = accumulated >= COMPLETION_DEG - 0.5f
                val tooQuick = reachedFullSweep && durationMs < MIN_TOTAL_DURATION_MS
                val complete = reachedFullSweep && !tooQuick

                val state = RotationState(
                    accumulatedDegrees = accumulated,
                    direction = lockedDirection,
                    angularVelocity = angularVelocity,
                    tooFast = event.timestamp < tooFastUntilNs,
                    reverseWarning = reverseAccumulated > REVERSE_WARN_THRESHOLD_DEG,
                    unstable = unstable,
                    tooQuickWarning = tooQuick,
                    isComplete = complete,
                    sensorAvailable = true,
                )
                trySend(state)
            }

            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }

        sensorManager.registerListener(
            listener,
            rotationSensor,
            SensorManager.SENSOR_DELAY_GAME,
        )

        awaitClose {
            sensorManager.unregisterListener(listener)
        }
    }

    companion object {
        /**
         * 방향 잠금에 필요한 누적 net yaw (signed) 의 절대값.
         *
         * per-sample 임계가 아니라 잠금 전까지의 누적 합 — 천천히 도는 사용자도
         * 충분한 sample 이 모이면 자연스럽게 잠긴다. 손 떨림(~0.1°/sample) 은 양/음
         * 으로 상쇄되어 누적이 거의 안 쌓이므로 false-lock 위험도 낮다.
         *
         * 진화: 5° per-sample (250°/s 필요, 폰을 세게 휘둘러야 함) → 1° per-sample
         * (50°/s, 여전히 천천히 도는 사용자에게 부족) → 3° 누적 net (실질 무관, 누적
         * 만 쌓이면 잠김).
         *
         * 잘못 잠겨도 REVERSE_RESET_THRESHOLD_DEG (90°) 가 자동 리셋.
         */
        const val MIN_DIRECTION_LOCK_DEG = 3f

        /** 사람이 자연스럽게 도는 속도 상한. 초과 시 tooFast 경고. */
        const val MAX_ANGULAR_VELOCITY_DEG_S = 80f

        /** tooFast 신호가 한 번 켜지면 1초간 유지 — 일시적 진동에 깜빡이지 않도록. */
        const val TOO_FAST_HOLD_MS = 1000L

        /** 역방향이 이 만큼 누적되면 사용자에게 경고 표시 (리셋은 안 함). */
        const val REVERSE_WARN_THRESHOLD_DEG = 30f

        /** 역방향 누적이 이 임계를 넘으면 진행도와 방향 잠금을 모두 초기화. */
        const val REVERSE_RESET_THRESHOLD_DEG = 90f

        /** 360° 회전 완료 기준. (실제 코드는 -0.5 마진을 둠) */
        const val COMPLETION_DEG = 360f

        /** 30°마다 1장씩 = 12장 균등 수집. */
        const val SNAPSHOT_INTERVAL_DEG = 30f

        /** 한 세션당 보관할 최대 스냅샷 수. */
        const val MAX_SNAPSHOTS = 12

        /** 360° 도달까지 최소로 걸려야 하는 시간 — 손목 회전 부정 시도 방어. */
        const val MIN_TOTAL_DURATION_MS = 10_000L

        /** 한 샘플당 pitch+roll 변화량이 이 값을 넘으면 unstable로 간주 (단위: degree). */
        const val UNSTABLE_TILT_PER_SAMPLE_DEG = 6.0

        /** unstable 신호 유지 시간 — 일시적 흔들림에 화면이 깜빡이지 않도록. */
        const val UNSTABLE_HOLD_MS = 400L
    }
}
