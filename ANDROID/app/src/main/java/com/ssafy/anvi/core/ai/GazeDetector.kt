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
     * @param isMirror 정면 카메라 사용 시 true (좌우 반전 보정)
     */
    fun getGazeDirection(result: FaceLandmarkerResult, isMirror: Boolean = true): String {
        val blendshapesOptional: Optional<List<List<Category>>> = result.faceBlendshapes()
        
        if (!blendshapesOptional.isPresent() || blendshapesOptional.get().isEmpty()) {
            return "인식 불가"
        }

        val faceBlendshapes: List<Category> = blendshapesOptional.get()[0]
        
        // 1. 수평 시선 (Left / Right)
        val eyeInLeft = faceBlendshapes.find { it.categoryName() == "eyeLookInLeft" }?.score() ?: 0f
        val eyeOutLeft = faceBlendshapes.find { it.categoryName() == "eyeLookOutLeft" }?.score() ?: 0f
        val eyeInRight = faceBlendshapes.find { it.categoryName() == "eyeLookInRight" }?.score() ?: 0f
        val eyeOutRight = faceBlendshapes.find { it.categoryName() == "eyeLookOutRight" }?.score() ?: 0f
        
        // (eyeOutLeft + eyeInRight) -> 사용자 기준 왼쪽 주시 점수
        // (eyeInLeft + eyeOutRight) -> 사용자 기준 오른쪽 주시 점수
        var horizontalScore = (eyeOutLeft + eyeInRight) - (eyeInLeft + eyeOutRight)
        
        // 거울 모드(전면 카메라)일 경우 방향 반전 보정
        if (isMirror) {
            horizontalScore *= -1
        }

        // 2. 수직 시선 (Up / Down)
        val eyeLookUpLeft = faceBlendshapes.find { it.categoryName() == "eyeLookUpLeft" } ?: faceBlendshapes.find { it.categoryName() == "eyeLookUpLeft" }
        val eyeLookUpRight = faceBlendshapes.find { it.categoryName() == "eyeLookUpRight" }
        val eyeLookDownLeft = faceBlendshapes.find { it.categoryName() == "eyeLookDownLeft" }
        val eyeLookDownRight = faceBlendshapes.find { it.categoryName() == "eyeLookDownRight" }

        val upScore = ((eyeLookUpLeft?.score() ?: 0f) + (eyeLookUpRight?.score() ?: 0f)) / 2f
        val downScore = ((eyeLookDownLeft?.score() ?: 0f) + (eyeLookDownRight?.score() ?: 0f)) / 2f

        // 3. 최종 판정 (임계값 조정)
        return when {
            upScore > 0.35f -> "상단 주시"
            downScore > 0.45f -> "하단 주시" // 키보드나 책상 보는 경우
            horizontalScore > 0.45f -> "우측 주시"
            horizontalScore < -0.45f -> "좌측 주시"
            else -> "정면 주시"
        }
    }
}
