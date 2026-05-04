package com.ssafy.anvi.core.ai.face

import android.graphics.PointF
import android.graphics.RectF

data class FaceDetectionResult(
    val bbox: RectF,
    val eye0: PointF,
    val eye1: PointF,
    val nose: PointF,
    val mouth: PointF,
    val score: Float,
)
