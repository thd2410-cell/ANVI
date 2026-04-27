package com.ssafy.anvi.core.ai

import android.util.Log
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import kotlin.math.abs
import kotlin.math.sqrt

/**
 * 안면 랜드마크의 기하학적 수치를 분석하여 사용자의 신원을 지속적으로 인증하는 클래스.
 * 정교한 Face Embedding 모델 이전에, 랜드마크 비율 기반의 경량 신원 확인을 수행합니다.
 */
class FaceIdentityAnalyzer {
    private val TAG = "FaceIdentityAnalyzer"
    
    // 기준 얼굴 프로필 (시험 시작 시 캡처됨)
    private var referenceProfile: List<Float>? = null
    
    // 인증 성공 여부 임계값 (거리가 낮을수록 동일인) - 기존 0.15에서 0.25로 완화
    private val MATCH_THRESHOLD = 0.25f
    
    // 신원 불일치 누적 카운트 (일시적 튀는 현상 방지)
    private var mismatchCount = 0
    private val MISMATCH_LIMIT = 10 

    /**
     * 현재 결과를 기준 프로필과 비교하여 본인 여부를 판단합니다.
     * @return true: 동일인으로 추정됨, false: 타인 또는 부정행위 의심
     */
    fun checkIdentity(result: FaceLandmarkerResult): Boolean {
        val landmarks = if (result.faceLandmarks().isNotEmpty()) result.faceLandmarks()[0] else return true
        
        // 고개를 너무 많이 돌렸을 때는 신원 확인을 잠시 중단 (왜곡 방지)
        if (!isFaceFrontal(landmarks)) {
            Log.d(TAG, "Face is not frontal, skipping identity check.")
            return true 
        }

        val currentProfile = extractGeometricProfile(result) ?: return true
        
        val reference = referenceProfile ?: run {
            referenceProfile = currentProfile
            Log.d(TAG, "Reference profile captured.")
            return true
        }

        val distance = calculateDistance(reference, currentProfile)
        Log.d(TAG, "Face Identity Distance: $distance")
        
        return if (distance < MATCH_THRESHOLD) {
            mismatchCount = 0
            true
        } else {
            mismatchCount++
            // 연속으로 10번 이상 틀려야 최종 불일치로 판정
            mismatchCount < MISMATCH_LIMIT
        }
    }

    /**
     * 고개가 정면을 향하고 있는지 대략적으로 판별합니다.
     */
    private fun isFaceFrontal(landmarks: List<com.google.mediapipe.tasks.vision.common.NormalizedLandmark>): Boolean {
        val leftEye = landmarks[33]
        val rightEye = landmarks[263]
        val nose = landmarks[1]
        
        val leftDist = dist(leftEye.x(), leftEye.y(), nose.x(), nose.y())
        val rightDist = dist(rightEye.x(), rightEye.y(), nose.x(), nose.y())
        
        // 코와 양 눈 사이의 거리 비율이 너무 차이나면 고개를 돌린 것
        val symmetryRatio = if (rightDist > 0) leftDist / rightDist else 1f
        return symmetryRatio in 0.6f..1.6f
    }

    private fun extractGeometricProfile(result: FaceLandmarkerResult): List<Float>? {
        if (result.faceLandmarks().isEmpty()) return null
        val landmarks = result.faceLandmarks()[0]
        
        val pLeftEye = landmarks[33]
        val pRightEye = landmarks[263]
        val pNose = landmarks[1]
        val pMouthL = landmarks[61]
        val pMouthR = landmarks[291]
        val pForehead = landmarks[10]
        val pChin = landmarks[152]

        val faceWidth = dist(pLeftEye.x(), pLeftEye.y(), pRightEye.x(), pRightEye.y())
        if (faceWidth == 0f) return null

        return listOf(
            dist(pLeftEye.x(), pLeftEye.y(), pNose.x(), pNose.y()) / faceWidth,
            dist(pRightEye.x(), pRightEye.y(), pNose.x(), pNose.y()) / faceWidth,
            dist(pMouthL.x(), pMouthL.y(), pMouthR.x(), pMouthR.y()) / faceWidth,
            dist(pForehead.x(), pForehead.y(), pChin.x(), pChin.y()) / faceWidth,
            dist(pNose.x(), pNose.y(), pChin.x(), pChin.y()) / faceWidth
        )
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2))
    }

    private fun calculateDistance(ref: List<Float>, cur: List<Float>): Float {
        var sum = 0f
        for (i in ref.indices) {
            val diff = ref[i] - cur[i]
            sum += diff * diff
        }
        return sqrt(sum)
    }

    fun reset() {
        referenceProfile = null
        mismatchCount = 0
    }
}
