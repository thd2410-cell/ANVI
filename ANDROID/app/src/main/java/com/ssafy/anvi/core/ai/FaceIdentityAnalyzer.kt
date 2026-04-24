package com.ssafy.anvi.core.ai

import android.util.Log
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import kotlin.math.sqrt

/**
 * 안면 랜드마크의 기하학적 수치를 분석하여 사용자의 신원을 지속적으로 인증하는 클래스.
 * 정교한 Face Embedding 모델 이전에, 랜드마크 비율 기반의 경량 신원 확인을 수행합니다.
 */
class FaceIdentityAnalyzer {
    private val TAG = "FaceIdentityAnalyzer"
    
    // 기준 얼굴 프로필 (시험 시작 시 캡처됨)
    private var referenceProfile: List<Float>? = null
    
    // 인증 성공 여부 임계값 (거리가 낮을수록 동일인)
    private val MATCH_THRESHOLD = 0.15f

    /**
     * 현재 결과를 기준 프로필과 비교하여 본인 여부를 판단합니다.
     * @return true: 동일인으로 추정됨, false: 타인 또는 부정행위 의심
     */
    fun checkIdentity(result: FaceLandmarkerResult): Boolean {
        val currentProfile = extractGeometricProfile(result) ?: return true // 얼굴 안 보이면 일단 패스
        
        val reference = referenceProfile ?: run {
            // 기준 프로필이 없으면 현재 얼굴을 기준으로 등록 (간이 등록 로직)
            referenceProfile = currentProfile
            Log.d(TAG, "Reference profile captured.")
            return true
        }

        // 유클리드 거리를 이용한 프로필 비교
        val distance = calculateDistance(reference, currentProfile)
        Log.d(TAG, "Face Identity Distance: $distance")
        
        return distance < MATCH_THRESHOLD
    }

    /**
     * 얼굴의 주요 랜드마크간 거리를 추출하고 정규화합니다.
     * (눈 간격, 코 높이, 입 넓이 등의 비율을 '지문'처럼 사용)
     */
    private fun extractGeometricProfile(result: FaceLandmarkerResult): List<Float>? {
        if (result.faceLandmarks().isEmpty()) return null
        
        val landmarks = result.faceLandmarks()[0]
        
        // 랜드마크 인덱스 (MediaPipe Face Mesh 기준)
        // 33, 263: 양쪽 눈 끝
        // 1: 코 끝
        // 61, 291: 입가 양 끝
        // 10, 152: 이마 끝, 턱 끝
        
        val pLeftEye = landmarks[33]
        val pRightEye = landmarks[263]
        val pNose = landmarks[1]
        val pMouthL = landmarks[61]
        val pMouthR = landmarks[291]
        val pForehead = landmarks[10]
        val pChin = landmarks[152]

        // 1. 얼굴 너비로 정규화 (스케일 불변성 확보)
        val faceWidth = dist(pLeftEye.x(), pLeftEye.y(), pRightEye.x(), pRightEye.y())
        if (faceWidth == 0f) return null

        // 2. 주요 신체 지수 추출
        return listOf(
            dist(pLeftEye.x(), pLeftEye.y(), pNose.x(), pNose.y()) / faceWidth,    // 눈-코 거리
            dist(pRightEye.x(), pRightEye.y(), pNose.x(), pNose.y()) / faceWidth,
            dist(pMouthL.x(), pMouthL.y(), pMouthR.x(), pMouthR.y()) / faceWidth, // 입 넓이 비율
            dist(pForehead.x(), pForehead.y(), pChin.x(), pChin.y()) / faceWidth, // 얼굴 상하 비율
            dist(pNose.x(), pNose.y(), pChin.x(), pChin.y()) / faceWidth          // 코-턱 비율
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
    }
}
