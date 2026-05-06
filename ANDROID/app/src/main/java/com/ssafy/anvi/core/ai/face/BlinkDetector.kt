package com.ssafy.anvi.core.ai.face

/**
 * 눈 깜빡임 사이클(열림 → 감김 → 다시 열림) 카운트.
 * ML Kit Face 의 eyeOpenProbability(0=감음, 1=뜸) 두 눈 평균을 사용한다.
 * 사진/영상 재생 같은 정적 스푸핑 차단용.
 */
class BlinkDetector(
    private val openThreshold: Float = FaceVerificationConfig.BLINK_OPEN_TH,
    private val closedThreshold: Float = FaceVerificationConfig.BLINK_CLOSED_TH,
) {
    private enum class State { OPEN, CLOSED }

    private var state: State = State.OPEN
    private var count: Int = 0

    val blinkCount: Int get() = count

    fun isSatisfied(required: Int = FaceVerificationConfig.BLINK_REQUIRED): Boolean = count >= required

    /**
     * 양쪽 눈의 eyeOpenProbability 입력 (ML Kit 원본).
     * 두 눈 평균이 OPEN → CLOSED → OPEN 으로 한 사이클 돌면 +1.
     */
    fun update(leftEyeOpen: Float, rightEyeOpen: Float) {
        if (leftEyeOpen < 0f || rightEyeOpen < 0f) return  // 정보 없음 케이스 무시
        val openScore = (leftEyeOpen + rightEyeOpen) * 0.5f
        when (state) {
            State.OPEN -> {
                if (openScore <= closedThreshold) state = State.CLOSED
            }
            State.CLOSED -> {
                if (openScore >= openThreshold) {
                    state = State.OPEN
                    count++
                }
            }
        }
    }

    fun reset() {
        state = State.OPEN
        count = 0
    }
}
