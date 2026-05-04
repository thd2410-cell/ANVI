package com.ssafy.anvi.core.ai.face

import kotlin.math.sqrt

class SequenceVerifier(
    private val targetCount: Int = FaceVerificationConfig.SEQ_TARGET,
    private val medianThreshold: Float = FaceVerificationConfig.SEQ_MEDIAN_TH,
    private val minThreshold: Float = FaceVerificationConfig.SEQ_MIN_TH,
    private val countThreshold: Float = FaceVerificationConfig.SEQ_COUNT_TH,
    private val countRatio: Float = FaceVerificationConfig.SEQ_COUNT_RATIO,
    private val stdMax: Float = FaceVerificationConfig.SEQ_STD_MAX,
) {
    private val scores = mutableListOf<Float>()

    data class Snapshot(
        val accepted: Int,
        val target: Int,
        val passing: Int,
        val median: Float,
        val min: Float,
        val std: Float,
    )

    fun add(score: Float) {
        scores.add(score)
    }

    fun reset() {
        scores.clear()
    }

    fun isComplete(): Boolean = scores.size >= targetCount

    fun decide(): Boolean {
        if (scores.size < targetCount) return false
        val sorted = scores.sorted()
        val median = sorted[sorted.size / 2]
        val minVal = sorted.first()
        val passing = scores.count { it >= countThreshold }
        val mean = scores.average().toFloat()
        val variance = scores.sumOf { ((it - mean) * (it - mean)).toDouble() }.toFloat() / scores.size
        val std = sqrt(variance.coerceAtLeast(0f))

        return median >= medianThreshold &&
            minVal >= minThreshold &&
            passing >= (targetCount * countRatio).toInt() &&
            std <= stdMax
    }

    fun snapshot(): Snapshot {
        if (scores.isEmpty()) {
            return Snapshot(
                accepted = 0,
                target = targetCount,
                passing = 0,
                median = 0f,
                min = 0f,
                std = 0f,
            )
        }
        val sorted = scores.sorted()
        val median = sorted[sorted.size / 2]
        val mean = scores.average().toFloat()
        val variance = scores.sumOf { ((it - mean) * (it - mean)).toDouble() }.toFloat() / scores.size
        val std = sqrt(variance.coerceAtLeast(0f))
        return Snapshot(
            accepted = scores.size,
            target = targetCount,
            passing = scores.count { it >= countThreshold },
            median = median,
            min = sorted.first(),
            std = std,
        )
    }
}
