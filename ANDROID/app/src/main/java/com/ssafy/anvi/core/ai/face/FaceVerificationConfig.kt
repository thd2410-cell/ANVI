package com.ssafy.anvi.core.ai.face

object FaceVerificationConfig {
    const val DETECTOR_ASSET = "face_detector.tflite"
    const val EMBEDDER_ASSET = "mobile_face_net.tflite"

    const val DETECT_SCORE_TH = 0.5f

    const val EMBED_INPUT_SIZE = 112
    const val EMBED_DIM = 192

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

    // 실측 분포 (2026-05-04):
    //   본인 vs 본인  median 0.33~0.38, min 0.17~0.33
    //   타인 vs 본인  median 0.258, min 0.219
    // → 본인 최저 0.33 / 타인 최고 0.26. 분리 마진을 양쪽으로 균등 분배해 0.30 부근으로 잡음.
    //   - SEQ_MEDIAN_TH = 0.30 : 본인은 0.33로 통과, 타인은 0.258로 차단
    //   - SEQ_MIN_TH    = 0.22 : 타인 min 0.219 바로 위
    //   - 마진이 좁으니(±0.04) 타인 케이스 추가 수집해 재조정 필요 (M5)
    const val SEQ_TARGET = 5
    const val SEQ_MEDIAN_TH = 0.30f
    const val SEQ_MIN_TH = 0.22f
    const val SEQ_COUNT_TH = 0.28f
    const val SEQ_COUNT_RATIO = 0.6f
    const val SEQ_STD_MAX = 0.15f

    const val SAMPLE_INTERVAL_NS = 500_000_000L
    const val MAX_DURATION_MS = 8_000L
}
