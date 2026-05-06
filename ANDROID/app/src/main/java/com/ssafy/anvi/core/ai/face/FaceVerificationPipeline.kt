package com.ssafy.anvi.core.ai.face

import android.content.Context
import android.graphics.Bitmap
import android.util.Log

class FaceVerificationPipeline(context: Context) {

    private val detector = MlKitFaceDetector()
    private val embedder = ArcFaceEmbedder(context)
    private val gate = FaceQualityGate()

    fun computeReference(idCardBitmap: Bitmap): FloatArray? {
        val detection = detector.detectFace(idCardBitmap) ?: run {
            val reason = "신분증에서 얼굴 검출 실패 (ML Kit)"
            Log.w(TAG, reason)
            FaceReferenceStore.markFailure(reason)
            return null
        }
        val areaRatio = (detection.bbox.width() * detection.bbox.height()) /
            (idCardBitmap.width.toFloat() * idCardBitmap.height.toFloat())
        Log.i(
            TAG,
            "신분증 얼굴 검출 — score=${"%.2f".format(detection.score)}, " +
                "bbox=${detection.bbox}, faceArea/imgArea=${"%.3f".format(areaRatio)}"
        )
        val quality = gate.checkStatic(idCardBitmap, detection)
        if (!quality.ok) {
            val reason = "${quality.reason ?: "품질 게이트"} (얼굴크기 ${"%.1f".format(quality.faceAreaRatio * 100)}%)"
            Log.w(TAG, "신분증 품질 게이트 실패 — $reason")
            FaceReferenceStore.markFailure(reason)
            return null
        }
        val aligned = FaceAligner.align(idCardBitmap, detection.eye0, detection.eye1)
        val embedding = embedder.embed(aligned)
        FaceReferenceStore.markSuccess()
        return embedding
    }

    fun matchOnce(frame: Bitmap, reference: FloatArray): MatchOutcome {
        val output = detector.detect(frame)
            ?: return MatchOutcome.Rejected("얼굴이 감지되지 않습니다", 0f)
        val detection = output.detection
        val quality = gate.checkLive(frame, detection)
        if (!quality.ok) {
            return MatchOutcome.Rejected(
                reason = quality.reason ?: "다시 시도해 주세요",
                faceAreaRatio = quality.faceAreaRatio,
                leftEyeOpen = output.leftEyeOpen,
                rightEyeOpen = output.rightEyeOpen,
            )
        }
        val aligned = FaceAligner.align(frame, detection.eye0, detection.eye1)
        val embedding = embedder.embed(aligned)
        val similarity = cosine(reference, embedding)
        return MatchOutcome.Score(
            cosine = similarity,
            faceAreaRatio = quality.faceAreaRatio,
            leftEyeOpen = output.leftEyeOpen,
            rightEyeOpen = output.rightEyeOpen,
        )
    }

    fun close() {
        detector.close()
        embedder.close()
    }

    companion object {
        private const val TAG = "FaceVerificationPipeline"
    }
}
