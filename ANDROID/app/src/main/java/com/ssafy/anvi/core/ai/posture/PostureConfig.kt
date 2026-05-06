package com.ssafy.anvi.core.ai.posture

object PostureConfig {
    // YOLO 검출 신뢰도 (ObjectDetector 기본값 0.25 와 별도로 사전점검 단계 추가 임계)
    const val MIN_DETECTION_SCORE = 0.30f

    // 응시자 상체 노출 — bbox 높이가 화면 높이에서 차지하는 비율
    const val EXAMINEE_HEIGHT_MIN = 0.50f
    const val EXAMINEE_HEIGHT_MAX = 0.95f

    // 응시자 머리 잘림 방지 — bbox.top 의 화면 비율 위치 (0=화면 최상단)
    const val EXAMINEE_TOP_MARGIN = 0.05f

    // 노트북 화면 적절한 크기 — bbox 면적이 화면 면적에서 차지하는 비율
    const val LAPTOP_AREA_MIN = 0.05f
    const val LAPTOP_AREA_MAX = 0.40f
}
