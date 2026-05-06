package com.ssafy.anvi.core.ai

import android.graphics.Bitmap
import android.graphics.Rect
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions

class IdCardDetector {
    private val options = FaceDetectorOptions.Builder()
        .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
        .build()

    private val detector = FaceDetection.getClient(options)
    private var onDetectionResult: ((Boolean, Rect?) -> Unit)? = null

    fun setOnDetectionResultListener(listener: (Boolean, Rect?) -> Unit) {
        onDetectionResult = listener
    }

    fun detect(bitmap: Bitmap, rotation: Int) {
        val image = InputImage.fromBitmap(bitmap, rotation)
        detector.process(image)
            .addOnSuccessListener { faces: List<Face> ->
                val largest = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() }
                onDetectionResult?.invoke(faces.isNotEmpty(), largest?.boundingBox)
            }
            .addOnFailureListener {
                onDetectionResult?.invoke(false, null)
            }
    }
}
