package com.ssafy.anvi.core.ai.face

sealed class MatchOutcome {
    abstract val faceAreaRatio: Float

    data class Score(val cosine: Float, override val faceAreaRatio: Float) : MatchOutcome()
    data class Rejected(val reason: String, override val faceAreaRatio: Float) : MatchOutcome()
}
