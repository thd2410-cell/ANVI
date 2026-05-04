package com.ssafy.anvi.core.ai

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import com.google.mediapipe.framework.image.BitmapImageBuilder
import com.google.mediapipe.tasks.components.containers.NormalizedLandmark
import com.google.mediapipe.tasks.core.BaseOptions
import com.google.mediapipe.tasks.vision.core.RunningMode
import com.google.mediapipe.tasks.vision.facelandmarker.FaceLandmarker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 시험 프레임의 응시자 얼굴을 픽셀화하여 비식별화하는 엔진.
 *
 * 호출만으로 새 [Bitmap]을 반환한다. 원본은 변경하지 않는다.
 *
 * **블러 정책 (negative filter)**
 * - extra_person YOLO bbox 안의 얼굴 → 클리어 유지 (감독관이 식별 가능해야 함)
 * - 그 외 모든 얼굴 (examinee 포함, 미분류 포함) → 픽셀화
 * - extraPersonBoxes 가 비어있으면 모든 얼굴 픽셀화 (privacy-first 안전 기본값)
 *
 * **모델**: 기존 `face_landmarker.task` 재사용 (assets에 이미 존재).
 * FaceAnalysisEngine 과 별도 인스턴스(IMAGE 모드, 멀티 페이스)이므로 동시 사용 가능.
 */
class FaceBlurEngine(
    context: Context,
    modelPath: String = "face_landmarker.task",
) {
    private val landmarker: FaceLandmarker = run {
        val baseOptions = BaseOptions.builder()
            .setModelAssetPath(modelPath)
            .build()
        val options = FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.IMAGE)
            .setNumFaces(MAX_FACES)
            .setOutputFaceBlendshapes(false)
            .build()
        FaceLandmarker.createFromOptions(context, options)
    }

    /**
     * @param input 원본 프레임
     * @param extraPersonBoxes 정규화 (0~1) 좌표의 extra_person bbox.
     *                         비어있으면 모든 얼굴 블러.
     * @return 픽셀화된 새 Bitmap (원본 유지)
     */
    suspend fun blurFaces(
        input: Bitmap,
        extraPersonBoxes: List<RectF> = emptyList(),
    ): Bitmap = withContext(Dispatchers.Default) {
        val faces = detectFaceBoxes(input)
        val toBlur = faces.filterNot { face ->
            isInsideAny(face.centerX(), face.centerY(), extraPersonBoxes)
        }
        if (toBlur.isEmpty()) {
            input.copy(input.config ?: Bitmap.Config.ARGB_8888, true)
        } else {
            applyPixelation(input, toBlur)
        }
    }

    fun close() {
        landmarker.close()
    }

    // 얼굴 478개 랜드마크의 min/max로 bbox 계산 후 padding으로 머리·턱까지 포함
    private fun detectFaceBoxes(bitmap: Bitmap): List<RectF> {
        val mpImage = BitmapImageBuilder(bitmap).build()
        val result = landmarker.detect(mpImage)
        return result.faceLandmarks().map { landmarks ->
            faceBoxFromLandmarks(landmarks)
        }
    }

    private fun faceBoxFromLandmarks(landmarks: List<NormalizedLandmark>): RectF {
        var minX = 1f; var minY = 1f; var maxX = 0f; var maxY = 0f
        for (lm in landmarks) {
            if (lm.x() < minX) minX = lm.x()
            if (lm.y() < minY) minY = lm.y()
            if (lm.x() > maxX) maxX = lm.x()
            if (lm.y() > maxY) maxY = lm.y()
        }
        // 랜드마크는 얼굴 윤곽만 잡으므로 머리 위·턱 아래까지 포함하도록 확장
        val padX = (maxX - minX) * BBOX_PADDING_RATIO
        val padY = (maxY - minY) * BBOX_PADDING_RATIO
        return RectF(
            (minX - padX).coerceIn(0f, 1f),
            (minY - padY).coerceIn(0f, 1f),
            (maxX + padX).coerceIn(0f, 1f),
            (maxY + padY).coerceIn(0f, 1f),
        )
    }

    private fun isInsideAny(cx: Float, cy: Float, boxes: List<RectF>): Boolean {
        for (b in boxes) if (b.contains(cx, cy)) return true
        return false
    }

    // 각 region을 작은 사이즈로 다운샘플 후 NEAREST로 업샘플하여 모자이크 효과
    private fun applyPixelation(src: Bitmap, regionsNormalized: List<RectF>): Bitmap {
        val output = src.copy(src.config ?: Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint().apply { isFilterBitmap = false } // NEAREST = 모자이크 보장
        val w = src.width
        val h = src.height
        for (r in regionsNormalized) {
            val left = (r.left * w).toInt().coerceIn(0, w - 1)
            val top = (r.top * h).toInt().coerceIn(0, h - 1)
            val right = (r.right * w).toInt().coerceIn(left + 1, w)
            val bottom = (r.bottom * h).toInt().coerceIn(top + 1, h)
            val regionWidth = right - left
            val regionHeight = bottom - top
            val cropped = Bitmap.createBitmap(src, left, top, regionWidth, regionHeight)
            val downW = (regionWidth / MOSAIC_BLOCK).coerceAtLeast(1)
            val downH = (regionHeight / MOSAIC_BLOCK).coerceAtLeast(1)
            val tiny = Bitmap.createScaledBitmap(cropped, downW, downH, false)
            canvas.drawBitmap(
                tiny,
                Rect(0, 0, downW, downH),
                Rect(left, top, right, bottom),
                paint,
            )
            cropped.recycle()
            tiny.recycle()
        }
        return output
    }

    private companion object {
        const val MAX_FACES = 5
        const val BBOX_PADDING_RATIO = 0.15f
        const val MOSAIC_BLOCK = 16
    }
}
