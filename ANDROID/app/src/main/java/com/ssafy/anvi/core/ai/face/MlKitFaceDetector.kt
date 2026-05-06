package com.ssafy.anvi.core.ai.face

import android.graphics.Bitmap
import android.graphics.PointF
import android.graphics.RectF
import com.google.android.gms.tasks.Tasks
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.Face
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import com.google.mlkit.vision.face.FaceLandmark

/**
 * ML Kit Face Detection 기반 검출기. BlazeFace(MediaPipe) 대체.
 * - landmarks (눈/코/입) 으로 ArcFace 정렬에 필요한 좌표 제공
 * - eyeOpenProbability 노출 → BlinkDetector 가 라이브니스 판정에 사용
 *
 * detect()는 Tasks.await()로 동기화한다. pipeline.matchOnce는 Dispatchers.Default 에서 호출되므로 main thread blocking 없음.
 */
class MlKitFaceDetector {

    data class Output(
        val detection: FaceDetectionResult,
        val leftEyeOpen: Float,   // 0=감음, 1=뜸 (ML Kit 원본)
        val rightEyeOpen: Float,
    )

    private val detector = FaceDetection.getClient(
        FaceDetectorOptions.Builder()
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_FAST)
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setClassificationMode(FaceDetectorOptions.CLASSIFICATION_MODE_ALL)
            .setMinFaceSize(0.05f)
            .build()
    )

    fun detect(bitmap: Bitmap): Output? {
        val image = InputImage.fromBitmap(bitmap, 0)
        val faces: List<Face> = try {
            Tasks.await(detector.process(image))
        } catch (e: Exception) {
            return null
        }
        if (faces.isEmpty()) return null

        val largest = faces.maxByOrNull { it.boundingBox.width() * it.boundingBox.height() } ?: return null
        return toOutput(largest)
    }

    /** FaceVerificationPipeline 호환용 — Output 에서 detection 만 추출. */
    fun detectFace(bitmap: Bitmap): FaceDetectionResult? = detect(bitmap)?.detection

    fun close() {
        detector.close()
    }

    private fun toOutput(face: Face): Output? {
        val box = face.boundingBox
        val bbox = RectF(box.left.toFloat(), box.top.toFloat(), box.right.toFloat(), box.bottom.toFloat())

        val mlLeftEye = face.getLandmark(FaceLandmark.LEFT_EYE)?.position ?: return null
        val mlRightEye = face.getLandmark(FaceLandmark.RIGHT_EYE)?.position ?: return null
        val nose = face.getLandmark(FaceLandmark.NOSE_BASE)?.position
            ?: PointF((mlLeftEye.x + mlRightEye.x) / 2f, (mlLeftEye.y + mlRightEye.y) / 2f)
        val mouthLeft = face.getLandmark(FaceLandmark.MOUTH_LEFT)?.position
        val mouthRight = face.getLandmark(FaceLandmark.MOUTH_RIGHT)?.position
        val mouthBottom = face.getLandmark(FaceLandmark.MOUTH_BOTTOM)?.position
        val mouth = when {
            mouthLeft != null && mouthRight != null ->
                PointF((mouthLeft.x + mouthRight.x) / 2f, (mouthLeft.y + mouthRight.y) / 2f)
            mouthBottom != null -> mouthBottom
            else -> nose
        }

        // ML Kit 의 명명 그대로 (LEFT_EYE = subject's left eye = 이미지의 오른쪽) 고정.
        // 이전엔 x 좌표로 좌우를 정렬했으나 사용자가 고개를 살짝 기울이면 두 눈 x 가
        // 뒤바뀌어 정렬된 얼굴이 거울 반사되는 문제가 있었음 (프레임 간 임베딩 일관성 손실).
        return Output(
            detection = FaceDetectionResult(
                bbox = bbox,
                eye0 = PointF(mlLeftEye.x, mlLeftEye.y),
                eye1 = PointF(mlRightEye.x, mlRightEye.y),
                nose = PointF(nose.x, nose.y),
                mouth = mouth,
                score = 1.0f,  // ML Kit은 신뢰도 점수 미제공 — 검출되었으면 1.0 고정
            ),
            leftEyeOpen = face.leftEyeOpenProbability ?: 1f,
            rightEyeOpen = face.rightEyeOpenProbability ?: 1f,
        )
    }
}
