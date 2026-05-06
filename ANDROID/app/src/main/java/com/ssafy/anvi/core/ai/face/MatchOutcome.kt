package com.ssafy.anvi.core.ai.face

sealed class MatchOutcome {
    abstract val faceAreaRatio: Float

    /**
     * @param leftEyeOpen / rightEyeOpen ML Kit 의 eyeOpenProbability (0=감음, 1=뜸).
     *   라이브 매칭 시 동시에 방출되어 BlinkDetector 입력으로 사용. -1f = 정보 없음(거부 케이스).
     */
    data class Score(
        val cosine: Float,
        override val faceAreaRatio: Float,
        val leftEyeOpen: Float = -1f,
        val rightEyeOpen: Float = -1f,
    ) : MatchOutcome()

    data class Rejected(
        val reason: String,
        override val faceAreaRatio: Float,
        val leftEyeOpen: Float = -1f,
        val rightEyeOpen: Float = -1f,
    ) : MatchOutcome()
}
