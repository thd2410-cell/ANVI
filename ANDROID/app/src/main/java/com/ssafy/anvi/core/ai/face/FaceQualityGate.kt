package com.ssafy.anvi.core.ai.face

import android.graphics.Bitmap
import android.graphics.Rect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot

data class QualityResult(val ok: Boolean, val reason: String?, val faceAreaRatio: Float) {
    companion object {
        fun ok(faceAreaRatio: Float) = QualityResult(true, null, faceAreaRatio)
        fun fail(reason: String, faceAreaRatio: Float) = QualityResult(false, reason, faceAreaRatio)
    }
}

class FaceQualityGate {

    fun checkStatic(bitmap: Bitmap, det: FaceDetectionResult): QualityResult = check(
        bitmap = bitmap,
        det = det,
        faceAreaMin = FaceVerificationConfig.STATIC_FACE_AREA_MIN,
        faceAreaMax = FaceVerificationConfig.STATIC_FACE_AREA_MAX,
        yawLimit = FaceVerificationConfig.STATIC_YAW_LIMIT,
        rollLimitDeg = FaceVerificationConfig.STATIC_ROLL_LIMIT_DEG,
        lumaMin = FaceVerificationConfig.STATIC_LUMA_MIN,
        lumaMax = FaceVerificationConfig.STATIC_LUMA_MAX,
        blurVarMin = FaceVerificationConfig.STATIC_BLUR_VAR_MIN,
    )

    fun checkLive(bitmap: Bitmap, det: FaceDetectionResult): QualityResult = check(
        bitmap = bitmap,
        det = det,
        faceAreaMin = FaceVerificationConfig.LIVE_FACE_AREA_MIN,
        faceAreaMax = FaceVerificationConfig.LIVE_FACE_AREA_MAX,
        yawLimit = FaceVerificationConfig.LIVE_YAW_LIMIT,
        rollLimitDeg = FaceVerificationConfig.LIVE_ROLL_LIMIT_DEG,
        lumaMin = FaceVerificationConfig.LIVE_LUMA_MIN,
        lumaMax = FaceVerificationConfig.LIVE_LUMA_MAX,
        blurVarMin = FaceVerificationConfig.LIVE_BLUR_VAR_MIN,
    )

    private fun check(
        bitmap: Bitmap,
        det: FaceDetectionResult,
        faceAreaMin: Float,
        faceAreaMax: Float,
        yawLimit: Float,
        rollLimitDeg: Float,
        lumaMin: Float,
        lumaMax: Float,
        blurVarMin: Float,
    ): QualityResult {
        val imgArea = bitmap.width.toFloat() * bitmap.height.toFloat()
        val rawArea = det.bbox.width().coerceAtLeast(0f) * det.bbox.height().coerceAtLeast(0f)
        val ratio = if (imgArea > 0f) (rawArea / imgArea).coerceIn(0f, 1f) else 0f

        if (ratio < faceAreaMin) return QualityResult.fail("조금 더 가까이 비춰 주세요", ratio)
        if (ratio > faceAreaMax) return QualityResult.fail("약간 멀리 비춰 주세요", ratio)

        val interEye = hypot((det.eye1.x - det.eye0.x).toDouble(), (det.eye1.y - det.eye0.y).toDouble()).toFloat()
        if (interEye <= 1f) return QualityResult.fail("얼굴 정렬을 인식하지 못했습니다", ratio)

        val midX = (det.eye0.x + det.eye1.x) * 0.5f
        val yaw = abs(det.nose.x - midX) / interEye
        if (yaw > yawLimit) return QualityResult.fail("정면을 비춰 주세요", ratio)

        val rollRad = atan2((det.eye1.y - det.eye0.y).toDouble(), (det.eye1.x - det.eye0.x).toDouble())
        val rollDeg = abs(rollRad * 180.0 / PI).toFloat()
        val rollNorm = if (rollDeg > 90f) abs(180f - rollDeg) else rollDeg
        if (rollNorm > rollLimitDeg) return QualityResult.fail("얼굴을 똑바로 세워 주세요", ratio)

        val faceCrop = clampToBitmap(det.bbox, bitmap)
        val (luma, lumaVar) = lumaStats(bitmap, faceCrop)
        if (luma < lumaMin) return QualityResult.fail("조명이 어둡습니다", ratio)
        if (luma > lumaMax) return QualityResult.fail("빛이 너무 밝습니다", ratio)
        if (lumaVar < blurVarMin) return QualityResult.fail("화면이 흐릿합니다 — 또렷하게 비춰 주세요", ratio)

        return QualityResult.ok(ratio)
    }

    private fun clampToBitmap(bbox: android.graphics.RectF, bitmap: Bitmap): Rect {
        val left = bbox.left.toInt().coerceIn(0, bitmap.width - 1)
        val top = bbox.top.toInt().coerceIn(0, bitmap.height - 1)
        val right = bbox.right.toInt().coerceIn(left + 1, bitmap.width)
        val bottom = bbox.bottom.toInt().coerceIn(top + 1, bitmap.height)
        return Rect(left, top, right, bottom)
    }

    private fun lumaStats(bitmap: Bitmap, rect: Rect): Pair<Float, Float> {
        val w = rect.width()
        val h = rect.height()
        if (w <= 0 || h <= 0) return 0f to 0f

        val stride = maxOf(1, minOf(w, h) / SAMPLE_GRID)
        var count = 0
        var sum = 0f
        var sumSq = 0f
        var y = rect.top
        while (y < rect.bottom) {
            var x = rect.left
            while (x < rect.right) {
                val p = bitmap.getPixel(x, y)
                val r = (p shr 16) and 0xFF
                val g = (p shr 8) and 0xFF
                val b = p and 0xFF
                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                sum += luma
                sumSq += luma * luma
                count++
                x += stride
            }
            y += stride
        }
        if (count == 0) return 0f to 0f
        val mean = sum / count
        val variance = (sumSq / count) - (mean * mean)
        return mean to variance.coerceAtLeast(0f)
    }

    companion object {
        private const val SAMPLE_GRID = 24
    }
}
