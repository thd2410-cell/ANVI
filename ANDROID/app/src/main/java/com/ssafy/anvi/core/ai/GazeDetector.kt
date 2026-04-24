package com.ssafy.anvi.core.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult

/**
 * MediaPipe Face Landmarker를 이용하여 사용자의 시선 방향을 추정하는 클래스.
 * 정면, 좌측 이탈, 우측 이탈 등을 감지하여 VLM 프롬프트의 기초 데이터를 제공합니다.
 */
class GazeDetector(
    private val context: Context,
    private val modelPath: String = "face_landmarker.task"
) {
    private var faceLandmarker: FaceLandmarker? = null
    private val TAG = "GazeDetector"

    var onGazeDetected: ((String) -> Unit)? = null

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
                    processResult(result)
                }
                .setErrorListener { error ->
                    Log.e(TAG, "FaceLandmarker Error: ${error.message}")
                }
                .setOutputFaceBlendshapes(true) // 시선 추정(Blendshapes) 활성화
                .setNumFaces(1)
                .build()

            faceLandmarker = FaceLandmarker.createFromOptions(context, options)
            Log.d(TAG, "FaceLandmarker setup successful")
        } catch (e: Exception) {
            Log.e(TAG, "FaceLandmarker setup failed: ${e.message}")
        }
    }

    /**
     * 비트맵 이미지를 분석하여 시선을 추정합니다.
     * (CameraX Analyzer에서 호출됨)
     */
    fun detect(bitmap: Bitmap, timestamp: Long) {
        val mpImage = BitmapImageBuilder(bitmap).build()
        faceLandmarker?.detectAsync(mpImage, timestamp)
    }

    private fun processResult(result: FaceLandmarkerResult) {
        if (result.faceBlendshapes().isEmpty()) {
            onGazeDetected?.invoke("인식 불가")
            return
        }

        // Blendshapes에서 시선 관련 데이터 추출 (0.0 ~ 1.0)
        val blendshapes = result.faceBlendshapes()[0]
        
        // 주요 시선 관련 인덱스 (MediaPipe Face Blendshapes 기준)
        // 13: eyeLookInLeft, 14: eyeLookOutLeft, 15: eyeLookInRight, 16: eyeLookOutRight
        // 17: eyeLookUpLeft, 18: eyeLookUpRight, 19: eyeLookDownLeft, 20: eyeLookDownRight
        
        val eyeInLeft = blendshapes.find { it.categoryName() == "eyeLookInLeft" }?.score() ?: 0f
        val eyeOutLeft = blendshapes.find { it.categoryName() == "eyeLookOutLeft" }?.score() ?: 0f
        val eyeInRight = blendshapes.find { it.categoryName() == "eyeLookInRight" }?.score() ?: 0f
        val eyeOutRight = blendshapes.find { it.categoryName() == "eyeLookOutRight" }?.score() ?: 0f
        
        val horizontalScore = (eyeOutLeft + eyeInRight) - (eyeInLeft + eyeOutRight)

        val gazeDirection = when {
            horizontalScore > 0.4f -> "우측 주시"
            horizontalScore < -0.4f -> "좌측 주시"
            else -> "정면 주시"
        }

        onGazeDetected?.invoke(gazeDirection)
    }

    fun close() {
        faceLandmarker?.close()
        faceLandmarker = null
    }
}
