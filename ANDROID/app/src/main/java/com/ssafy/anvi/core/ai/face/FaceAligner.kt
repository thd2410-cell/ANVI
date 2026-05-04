package com.ssafy.anvi.core.ai.face

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PointF

object FaceAligner {

    private val PAINT = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    fun align(source: Bitmap, eye0: PointF, eye1: PointF): Bitmap {
        val size = FaceVerificationConfig.EMBED_INPUT_SIZE
        val srcPts = floatArrayOf(eye0.x, eye0.y, eye1.x, eye1.y)
        val matrix = Matrix().apply {
            setPolyToPoly(srcPts, 0, FaceVerificationConfig.EYE_DST, 0, 2)
        }
        val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        Canvas(out).drawBitmap(source, matrix, PAINT)
        return out
    }
}
