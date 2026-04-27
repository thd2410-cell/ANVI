package com.ssafy.anvi.core.ai

import android.content.Context
import android.graphics.Bitmap
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarkerResult
import kotlin.math.pow
import kotlin.math.sqrt

/**
 * 모바일 최적화 안면 인식 엔진 (Geometric-Weighted)
 * 단순히 거리를 재는 것이 아니라, 특징점별 중요도(가중치)를 설정하여
 * 타인과의 변별력을 극대화합니다.
 */
class FaceIdentityAnalyzer(context: Context) {
    private var referenceProfile: List<Float>? = null
    private var mismatchCount: Int = 0
    
    // 특징점별 변별력 가중치 (눈 사이 거리나 얼굴 높이 등 고유한 값이 큰 쪽에 높은 가중치 부여)
    private val weights = listOf(
        1.5f, 1.5f, // 눈-코 (중요)
        1.2f,       // 입 너비
        2.0f,       // 얼굴 전체 높이 (매우 중요)
        1.5f,       // 코-턱
        1.0f, 1.0f, // 눈-눈썹 (보통)
        1.0f,       // 코 너비
        1.2f,       // 코-인중
        0.8f,       // 입술 두께
        1.0f        // 눈 간격
    )

    fun checkIdentity(bitmap: Bitmap, result: FaceLandmarkerResult): Boolean {
        val similarity = getSimilarity(bitmap, result)
        // 내부 기준선 60% (매우 엄격해진 수치 기반)
        return similarity >= 0.60f
    }

    /**
     * 가중치가 적용된 거리를 계산하고, 비선형(Exponential) 매핑을 통해 
     * 미세한 차이에도 점수가 크게 깎이도록 설계하여 변별력을 높입니다.
     */
    fun getSimilarity(bitmap: Bitmap, result: FaceLandmarkerResult): Float {
        val currentProfile = extractProfileFromBitmap(bitmap, result) ?: return 0f
        val reference = referenceProfile ?: return 0f
        
        val weightedDist = calculateWeightedDistance(reference, currentProfile)
        
        // 카메라의 왜곡(Fisheye 등), 2D 신분증 사진과 3D 라이브 캠 간의 입체감 차이 등을 고려하여 
        // 페널티 인자를 2.5f -> 1.8f 로 하향 조정하여 정상 사용자라면 90% 이상을 쉽게 채울 수 있도록 완화합니다.
        val score = 1.0f / (1.0f + (weightedDist * 1.8f).pow(2))
        
        return Math.max(0f, Math.min(1f, score))
    }

    fun setReferenceProfile(profile: List<Float>) {
        this.referenceProfile = profile
    }

    fun extractProfileFromBitmap(bitmap: Bitmap, result: FaceLandmarkerResult): List<Float>? {
        if (result.faceLandmarks().isEmpty()) return null
        val landmarks = result.faceLandmarks()[0]

        val w = bitmap.width.toFloat()
        val h = bitmap.height.toFloat()

        val pForehead   = landmarks[10]
        val pChin       = landmarks[152]
        val pNoseTip    = landmarks[1]
        val pLeftEye    = landmarks[33]
        val pRightEye   = landmarks[263]
        val pLeftEyebrow  = landmarks[105]
        val pRightEyebrow = landmarks[334]
        val pMouthL     = landmarks[61]
        val pMouthR     = landmarks[291]
        val pNoseL      = landmarks[102]
        val pNoseR      = landmarks[331]
        val pMouthTop   = landmarks[0]
        val pMouthBottom = landmarks[17]

        // 실제 픽셀 좌표로 변환해서 거리 계산 → 종횡비가 달라도 동일한 척도 유지
        fun px(lm: com.google.mediapipe.tasks.components.containers.NormalizedLandmark) =
            Pair(lm.x() * w, lm.y() * h)

        fun d(a: Pair<Float,Float>, b: Pair<Float,Float>) =
            dist(a.first, a.second, b.first, b.second)

        val eyeL = px(pLeftEye); val eyeR = px(pRightEye)
        val faceWidth = d(eyeL, eyeR)
        if (faceWidth == 0f) return null

        return listOf(
            d(eyeL, px(pNoseTip))      / faceWidth,
            d(eyeR, px(pNoseTip))      / faceWidth,
            d(px(pMouthL), px(pMouthR)) / faceWidth,
            d(px(pForehead), px(pChin)) / faceWidth,
            d(px(pNoseTip), px(pChin))  / faceWidth,
            d(eyeL, px(pLeftEyebrow))   / faceWidth,
            d(eyeR, px(pRightEyebrow))  / faceWidth,
            d(px(pNoseL), px(pNoseR))   / faceWidth,
            d(px(pNoseTip), px(pMouthTop))    / faceWidth,
            d(px(pMouthTop), px(pMouthBottom)) / faceWidth,
            d(eyeL, eyeR)              / faceWidth,
        )
    }

    private fun dist(x1: Float, y1: Float, x2: Float, y2: Float): Float {
        return sqrt((x1 - x2) * (x1 - x2) + (y1 - y2) * (y1 - y2))
    }

    private fun calculateWeightedDistance(ref: List<Float>, cur: List<Float>): Float {
        var sum = 0f
        for (i in ref.indices) {
            val weight = if (i < weights.size) weights[i] else 1.0f
            val diff = (ref[i] - cur[i]) * weight
            sum += diff * diff
        }
        return sqrt(sum)
    }

    fun reset() {
        referenceProfile = null
        mismatchCount = 0
    }
}
