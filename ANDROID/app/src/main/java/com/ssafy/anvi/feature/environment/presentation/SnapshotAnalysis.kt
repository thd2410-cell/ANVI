package com.ssafy.anvi.feature.environment.presentation

import com.ssafy.anvi.feature.monitoring.data.DetectionResult

/**
 * 한 장 스냅샷 + YOLO 추론 결과 묶음.
 *
 * @property detections 모델이 검출한 모든 객체 (examinee 등 정상 클래스 포함)
 * @property cheatingDetections detections 중 부정행위 클래스만 필터링
 *   (book/cell_phone/earphone/extra_person/laptop/smartwatch — examinee, mask 제외)
 */
data class SnapshotAnalysis(
    val snapshot: EnvironmentSnapshot,
    val detections: List<DetectionResult>,
    val cheatingDetections: List<DetectionResult>,
) {
    /** 이 스냅샷에 부정 객체가 한 건이라도 검출됐는지. */
    val hasCheating: Boolean get() = cheatingDetections.isNotEmpty()
}

/**
 * 결과 화면(EnvironmentResultScreen) 전용 UI 상태.
 *
 * 분석은 360° 완료 직후 ViewModel이 자동 트리거. UI는 [isAnalyzing] 동안 진행 인디케이터를
 * 보이고, 완료되면 [analyses]를 그리드로 표시한다.
 *
 * **다음 단계 진행 조건**: [isClean] == true (위반 0장).
 * 1장이라도 위반 시 다음 버튼은 비활성화하고 재촬영만 허용 — 사용자가 부정 물체를
 * 정리한 뒤 재촬영해야 통과 가능하도록 강제한다.
 */
data class EnvironmentResultUiState(
    val isAnalyzing: Boolean = false,
    val analyses: List<SnapshotAnalysis> = emptyList(),
) {
    val totalSnapshots: Int get() = analyses.size
    val violatedSnapshots: Int get() = analyses.count { it.hasCheating }
    val isClean: Boolean get() = analyses.isNotEmpty() && violatedSnapshots == 0
}
