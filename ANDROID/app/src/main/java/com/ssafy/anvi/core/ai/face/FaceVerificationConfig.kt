package com.ssafy.anvi.core.ai.face

object FaceVerificationConfig {
    const val DETECTOR_ASSET = "face_detector.tflite"
    const val EMBEDDER_ASSET = "w600k_r50_fp16.tflite"  // ArcFace ResNet-50, FP16 양자화

    const val DETECT_SCORE_TH = 0.5f

    const val EMBED_INPUT_SIZE = 112
    const val EMBED_DIM = 512   // ArcFace ResNet-50 출력 차원

    val EYE_DST = floatArrayOf(38.29f, 51.69f, 73.53f, 51.50f)

    const val LIVE_FACE_AREA_MIN = 0.20f
    const val LIVE_FACE_AREA_MAX = 0.65f
    const val LIVE_YAW_LIMIT = 0.30f
    const val LIVE_ROLL_LIMIT_DEG = 12f
    const val LIVE_LUMA_MIN = 60f
    const val LIVE_LUMA_MAX = 200f
    const val LIVE_BLUR_VAR_MIN = 250f

    // 신분증 단계는 카메라 전체 프레임 안에 작은 카드가 있고,
    // 그 안에 더 작은 얼굴 사진이 있어 면적 비율이 매우 작다 (수 %).
    const val STATIC_FACE_AREA_MIN = 0.015f
    const val STATIC_FACE_AREA_MAX = 0.85f
    const val STATIC_YAW_LIMIT = 0.70f
    const val STATIC_ROLL_LIMIT_DEG = 40f
    const val STATIC_LUMA_MIN = 25f
    const val STATIC_LUMA_MAX = 245f
    const val STATIC_BLUR_VAR_MIN = 20f

    // 실측 분포 (2026-05-06, w600k_r50_fp16.tflite + 2점 정렬 + 신분증 면적 ~27%):
    //   본인 vs 본인  median 0.36 ± 0.01, min 0.29~0.34
    // ArcFace 표준 분포(본인 0.6+)보다 낮은 이유: 신분증 안 작은 얼굴 + 2점(눈) 정렬 한계 +
    // 인쇄물 vs 라이브 도메인 갭. 임계값을 실측 분포에 맞춰 조정.
    // 타인 분포 측정 후 재조정 필요 (보안 마진 좁을 수 있음).
    const val SEQ_TARGET = 5
    const val SEQ_MEDIAN_TH = 0.32f
    const val SEQ_MIN_TH = 0.25f
    const val SEQ_COUNT_TH = 0.30f
    const val SEQ_COUNT_RATIO = 0.6f
    const val SEQ_STD_MAX = 0.15f

    const val SAMPLE_INTERVAL_NS = 500_000_000L
    const val MAX_DURATION_MS = 8_000L

    // 라이브니스 (눈 깜빡임 챌린지) — ML Kit eyeOpenProbability 기준 (0=감음, 1=뜸)
    const val BLINK_CLOSED_TH = 0.30f      // 평균 < 0.30 = 눈 감은 상태
    const val BLINK_OPEN_TH = 0.70f        // 평균 > 0.70 = 눈 뜬 상태
    const val BLINK_REQUIRED = 1           // 시퀀스 동안 깜빡임 N회 필요
    const val BLINK_DEADLINE_MS = 10_000L  // 진입 후 N초 안에 깜빡여야 함
}
