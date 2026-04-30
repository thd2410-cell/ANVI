package com.ssafy.anvi.feature.environment.presentation

import com.ssafy.anvi.feature.environment.sensor.Direction

/**
 * 360° 환경 촬영 진행 화면(EnvironmentCaptureScreen)의 UI 상태.
 *
 * @property isStarted 사용자가 START 버튼을 눌러 추적이 시작됐는지
 *   (false면 ReadyOverlay만 표시 — orientation 변경을 위한 자세잡기 시간 확보)
 * @property progress 0.0 ~ 1.0 정규화된 진행도 (UI 진행 링용)
 * @property degrees 누적 회전 각도 (정수 deg)
 * @property direction 잠긴 회전 방향 (확정 전엔 null)
 * @property tooFast 회전이 너무 빠름
 * @property reverseWarning 잠긴 방향과 반대로 회전 중
 * @property unstable pitch/roll 흔들림 큼 — 시각 경고만 (진행 누적은 계속)
 * @property tooQuickWarning 360° 도달했지만 최소 시간 미달 — 부정 시도 의심
 * @property capturedSnapshots 지금까지 수집된 스냅샷 수 (0 ~ 12)
 * @property snapshots 누적된 JPG 스냅샷 (UI 스트립용 reactive 노출)
 * @property isComplete 정상 360° + 최소 시간 통과 — 결과 화면으로 자동 전환 트리거
 * @property sensorAvailable 회전 벡터 센서 지원 여부
 * @property justReset 직전 진행이 90° 이상이었는데 갑자기 5° 미만으로 떨어진 상태
 *   (자동 리셋 직후 안내 텍스트 표시용)
 */
data class EnvironmentScanUiState(
    val isStarted: Boolean = false,
    val progress: Float = 0f,
    val degrees: Int = 0,
    val direction: Direction? = null,
    val tooFast: Boolean = false,
    val reverseWarning: Boolean = false,
    val unstable: Boolean = false,
    val tooQuickWarning: Boolean = false,
    val capturedSnapshots: Int = 0,
    val snapshots: List<EnvironmentSnapshot> = emptyList(),
    val isComplete: Boolean = false,
    val sensorAvailable: Boolean = true,
    val justReset: Boolean = false,
)
