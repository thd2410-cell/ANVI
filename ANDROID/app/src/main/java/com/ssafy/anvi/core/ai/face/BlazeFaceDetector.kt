package com.ssafy.anvi.core.ai.face

import android.content.Context
import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.RectF
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facedetector.FaceDetector

class BlazeFaceDetector(context: Context) {

    private val detector: FaceDetector = FaceDetector.createFromOptions(
        context,
        FaceDetector.FaceDetectorOptions.builder()
            .setBaseOptions(
                BaseOptions.builder()
                    .setModelAssetPath(FaceVerificationConfig.DETECTOR_ASSET)
                    .build()
            )
            .setRunningMode(RunningMode.IMAGE)
            .setMinDetectionConfidence(FaceVerificationConfig.DETECT_SCORE_TH)
            .build()
    )

    fun detect(bitmap: Bitmap): FaceDetectionResult? {
        val mpImage = BitmapImageBuilder(bitmap).build()
        val result = detector.detect(mpImage)
        val detections = result.detections() ?: return null
        if (detections.isEmpty()) return null

        val best = detections.maxByOrNull { d ->
            d.categories().firstOrNull()?.score() ?: 0f
        } ?: return null

        val box = best.boundingBox()
        val bbox = RectF(box.left, box.top, box.right, box.bottom)
        val score = best.categories().firstOrNull()?.score() ?: 0f

        val keypoints = best.keypoints().orElse(null) ?: return null
        if (keypoints.size < 4) return null

        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()
        fun pt(idx: Int): PointF = PointF(keypoints[idx].x() * w, keypoints[idx].y() * h)

        return FaceDetectionResult(
            bbox = bbox,
            eye0 = pt(0),
            eye1 = pt(1),
            nose = pt(2),
            mouth = pt(3),
            score = score,
        )
    }

    fun close() {
        detector.close()
    }
}
