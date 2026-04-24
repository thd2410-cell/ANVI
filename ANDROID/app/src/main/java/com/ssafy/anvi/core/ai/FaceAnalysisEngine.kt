package com.ssafy.anvi.core.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import java.util.Optional

/**
 * MediaPipe Face Landmarker를 통합 관리하는 엔진 클래스.
 * Gaze 분석, Identity 분석 등 얼굴 관련 AI 모듈들이 이 엔진의 결과를 공유합니다.
 */
class FaceAnalysisEngine(
    private val context: Context,
    private val modelPath: String = "face_landmarker.task"
) {
    private var faceLandmarker: FaceLandmarker? = null
    private val TAG = "FaceAnalysisEngine"

    // 분석 결과를 공유받을 리스너들
    var onResult: ((FaceLandmarkerResult) -> Unit)? = null

    init {
        setupFaceLandmarker()
    }

    private fun setupFaceLandmarker() {
        try {
            val baseOptions = BaseOptions.builder()
                .setModelAssetPath(modelPath)
                .build()

            val options = FaceLandmarker.FaceLandmarkerOptions.builder()
                .setBaseOptions(baseOptions)
                .setRunningMode(RunningMode.LIVE_STREAM)
                .setResultListener { result, _ ->
                    onResult?.invoke(result)
                }
                .setErrorListener { error ->
                    Log.e(TAG, "FaceLandmarker Error: ${error.message}")
                }
                .setOutputFaceBlendshapes(true)
                .setNumFaces(1)
                .build()

            faceLandmarker = FaceLandmarker.createFromOptions(context, options)
            Log.d(TAG, "FaceAnalysisEngine setup success")
        } catch (e: Exception) {
            Log.e(TAG, "FaceAnalysisEngine setup failed: ${e.message}")
        }
    }

    /**
     * 프레임을 분석기에 투입합니다.
     */
    fun analyze(bitmap: Bitmap, timestamp: Long) {
        val mpImage = BitmapImageBuilder(bitmap).build()
        faceLandmarker?.detectAsync(mpImage, timestamp)
    }

    fun close() {
        faceLandmarker?.close()
        faceLandmarker = null
    }
}
