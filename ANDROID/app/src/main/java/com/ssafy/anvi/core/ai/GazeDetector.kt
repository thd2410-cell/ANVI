package com.ssafy.anvi.core.ai

import com.google.mediapipe.tasks.components.containers.Category
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import java.util.Optional

/**
 * FaceAnalysisEngine으로부터 전달받은 랜드마크 데이터를 기반으로
 * 사용자의 시선 방향(Gaze)을 판별하는 분석 유틸리티 클래스.
 */
class GazeDetector {
    
    /**
     * 분석 결과로부터 시선 방향 스트링을 산출합니다.
     */
    fun getGazeDirection(result: FaceLandmarkerResult): String {
        val blendshapesOptional: Optional<List<List<Category>>> = result.faceBlendshapes()
        
        if (!blendshapesOptional.isPresent() || blendshapesOptional.get().isEmpty()) {
            return "인식 불가"
        }

        // 첫 번째 얼굴 데이터 추출
        val faceBlendshapes: List<Category> = blendshapesOptional.get()[0]
        
        // 시선 관련 지표 추출 (eyeLookIn/Out)
        val eyeInLeft = faceBlendshapes.find { it.categoryName() == "eyeLookInLeft" }?.score() ?: 0f
        val eyeOutLeft = faceBlendshapes.find { it.categoryName() == "eyeLookOutLeft" }?.score() ?: 0f
        val eyeInRight = faceBlendshapes.find { it.categoryName() == "eyeLookInRight" }?.score() ?: 0f
        val eyeOutRight = faceBlendshapes.find { it.categoryName() == "eyeLookOutRight" }?.score() ?: 0f
        
        // 수평 시선 점수 계산
        val horizontalScore = (eyeOutLeft + eyeInRight) - (eyeInLeft + eyeOutRight)

        return when {
            horizontalScore > 0.4f -> "우측 주시"
            horizontalScore < -0.4f -> "좌측 주시"
            else -> "정면 주시"
        }
    }
}
