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
import com.google.mediapipe.tasks.vision.poselandmarker.PoseLandmarker
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * 시험 프레임의 응시자 얼굴 중앙(눈·코·입) 만 픽셀화하여 비식별화하는 엔진.
 *
 * 호출만으로 새 [Bitmap]을 반환한다. 원본은 변경하지 않는다.
 *
 * **검출 다층 구조 (옆/뒷모습 대응)**
 * 1. PoseLandmarker — 코·눈·입 키포인트로 얼굴 중앙 영역 추정. 옆모습 강함.
 * 2. FaceLandmarker — 정면 얼굴 정밀 bbox (눈썹·눈·코·입 인덱스만 사용).
 * 3. 두 결과를 union 으로 모아 픽셀화 영역 산출.
 *
 * **블러 영역 정책 (privacy vs. evidence visibility)**
 * - 가로: 양 눈 바깥쪽 코너까지만 — **귀 영역은 일부러 제외**해서 무선 이어폰처럼
 *   귀에 착용하는 부정행위 객체가 모자이크에 가려지지 않도록.
 * - 세로: 눈썹 위 ~ 아랫입술 아래 — 이마/턱선은 신원 식별 기여도 낮아 제외.
 * - 화면에 잡힌 모든 사람의 얼굴 중앙 영역 → 픽셀화 (응시자·다른 사람 구분 없음).
 * - extraPersonBoxes 파라미터는 호환성 유지용 — 현재 호출처는 항상 빈 리스트 전달.
 *
 * **모델**: 두 .task 모두 assets에 번들되어 있어야 함.
 * - face_landmarker.task (기존)
 * - pose_landmarker_lite.task (신규)
 */
class FaceBlurEngine(
    context: Context,
    faceModelPath: String = "face_landmarker.task",
    poseModelPath: String = "pose_landmarker_lite.task",
) {
    private val faceLandmarker: FaceLandmarker = run {
        val baseOptions = BaseOptions.builder().setModelAssetPath(faceModelPath).build()
        val options = FaceLandmarker.FaceLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.IMAGE)
            .setNumFaces(MAX_PEOPLE)
            .setOutputFaceBlendshapes(false)
            .build()
        FaceLandmarker.createFromOptions(context, options)
    }

    private val poseLandmarker: PoseLandmarker = run {
        val baseOptions = BaseOptions.builder().setModelAssetPath(poseModelPath).build()
        val options = PoseLandmarker.PoseLandmarkerOptions.builder()
            .setBaseOptions(baseOptions)
            .setRunningMode(RunningMode.IMAGE)
            .setNumPoses(MAX_PEOPLE)
            .build()
        PoseLandmarker.createFromOptions(context, options)
    }

    /**
     * @param input 원본 프레임
     * @param extraPersonBoxes 호환성 유지용 — 비어있으면 모든 머리 블러 (현재 권장 동작).
     *                         과거 정책에서 extra_person bbox 안의 머리만 블러 제외했던 인터페이스 잔재.
     * @return 픽셀화된 새 Bitmap (원본 유지)
     */
    suspend fun blurFaces(
        input: Bitmap,
        extraPersonBoxes: List<RectF> = emptyList(),
    ): Bitmap = withContext(Dispatchers.Default) {
        val poseHeads = detectHeadsViaPose(input)
        val faceHeads = detectFaceBoxes(input)
        val allHeads = poseHeads + faceHeads
        val toBlur = allHeads.filterNot { head ->
            isInsideAny(head.centerX(), head.centerY(), extraPersonBoxes)
        }
        if (toBlur.isEmpty()) {
            input.copy(input.config ?: Bitmap.Config.ARGB_8888, true)
        } else {
            applyPixelation(input, toBlur)
        }
    }

    fun close() {
        faceLandmarker.close()
        poseLandmarker.close()
    }

    // FaceLandmarker — 정면 얼굴이 잡혔을 때만 결과 반환.
    // 478개 전체가 아닌 inner-face 인덱스만 사용해 가로 폭을 양 눈 끝까지로 좁힘 (귀 제외).
    private fun detectFaceBoxes(bitmap: Bitmap): List<RectF> {
        val mpImage = BitmapImageBuilder(bitmap).build()
        val result = faceLandmarker.detect(mpImage)
        return result.faceLandmarks().map { faceBoxFromLandmarks(it) }
    }

    private fun faceBoxFromLandmarks(landmarks: List<NormalizedLandmark>): RectF {
        var minX = 1f; var minY = 1f; var maxX = 0f; var maxY = 0f
        for (idx in INNER_FACE_INDICES) {
            if (idx >= landmarks.size) continue
            val lm = landmarks[idx]
            if (lm.x() < minX) minX = lm.x()
            if (lm.y() < minY) minY = lm.y()
            if (lm.x() > maxX) maxX = lm.x()
            if (lm.y() > maxY) maxY = lm.y()
        }
        return expandBox(minX, minY, maxX, maxY, FACE_PADDING_RATIO)
    }

    // PoseLandmarker — 코·눈·입 키포인트로 얼굴 중앙 영역만 추정.
    // 일부러 EAR 키포인트는 제외 — 무선 이어폰이 모자이크 영역에 들어가지 않도록.
    private fun detectHeadsViaPose(bitmap: Bitmap): List<RectF> {
        val mpImage = BitmapImageBuilder(bitmap).build()
        val result = poseLandmarker.detect(mpImage)
        return result.landmarks().mapNotNull { person -> headBoxFromPose(person) }
    }

    private fun headBoxFromPose(person: List<NormalizedLandmark>): RectF? {
        if (person.size < POSE_LEFT_SHOULDER + 1) return null

        // 얼굴 중앙 키포인트만 — 귀(EAR) 제외해 가로 폭이 눈·입 범위로 한정됨.
        val headIdxs = intArrayOf(
            POSE_NOSE, POSE_LEFT_EYE, POSE_RIGHT_EYE,
            POSE_MOUTH_LEFT, POSE_MOUTH_RIGHT,
        )
        val visibleHead = headIdxs.map { person[it] }.filter { isVisible(it) }
        if (visibleHead.isEmpty()) return null

        var minX = 1f; var minY = 1f; var maxX = 0f; var maxY = 0f
        for (lm in visibleHead) {
            if (lm.x() < minX) minX = lm.x()
            if (lm.y() < minY) minY = lm.y()
            if (lm.x() > maxX) maxX = lm.x()
            if (lm.y() > maxY) maxY = lm.y()
        }

        // 어깨 너비를 padding 기준으로 사용 (사람 크기에 비례한 영역 확장).
        // ratio 를 작게 잡아 귀 쪽으로 번지지 않게 한다.
        val ls = person[POSE_LEFT_SHOULDER]
        val rs = person[POSE_RIGHT_SHOULDER]
        val shoulderSpan = if (isVisible(ls) && isVisible(rs)) abs(ls.x() - rs.x()) else (maxX - minX)
        val pad = (shoulderSpan * POSE_HEAD_PADDING_RATIO).coerceAtLeast(0.01f)

        return expandBox(minX, minY, maxX, maxY, paddingX = pad, paddingY = pad * 1.2f)
    }

    private fun isVisible(lm: NormalizedLandmark): Boolean {
        val v = lm.visibility().orElse(0f)
        val p = lm.presence().orElse(0f)
        return v >= MIN_VISIBILITY && p >= MIN_PRESENCE
    }

    private fun expandBox(
        minX: Float, minY: Float, maxX: Float, maxY: Float,
        ratio: Float,
    ): RectF {
        val padX = (maxX - minX) * ratio
        val padY = (maxY - minY) * ratio
        return expandBox(minX, minY, maxX, maxY, padX, padY)
    }

    private fun expandBox(
        minX: Float, minY: Float, maxX: Float, maxY: Float,
        paddingX: Float, paddingY: Float,
    ): RectF = RectF(
        (minX - paddingX).coerceIn(0f, 1f),
        (minY - paddingY).coerceIn(0f, 1f),
        (maxX + paddingX).coerceIn(0f, 1f),
        (maxY + paddingY).coerceIn(0f, 1f),
    )

    private fun isInsideAny(cx: Float, cy: Float, boxes: List<RectF>): Boolean {
        for (b in boxes) if (b.contains(cx, cy)) return true
        return false
    }

    // 각 region을 작은 사이즈로 다운샘플 후 NEAREST로 업샘플하여 모자이크 효과
    private fun applyPixelation(src: Bitmap, regionsNormalized: List<RectF>): Bitmap {
        val output = src.copy(src.config ?: Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint().apply { isFilterBitmap = false }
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
        const val MAX_PEOPLE = 5
        const val FACE_PADDING_RATIO = 0.05f
        const val POSE_HEAD_PADDING_RATIO = 0.10f
        const val MOSAIC_BLOCK = 16
        const val MIN_VISIBILITY = 0.5f
        const val MIN_PRESENCE = 0.5f

        // MediaPipe Pose 33-keypoint indices (EAR 는 의도적으로 사용하지 않음 — 이어폰 가시성 확보)
        const val POSE_NOSE = 0
        const val POSE_LEFT_EYE = 2
        const val POSE_RIGHT_EYE = 5
        const val POSE_MOUTH_LEFT = 9
        const val POSE_MOUTH_RIGHT = 10
        const val POSE_LEFT_SHOULDER = 11
        const val POSE_RIGHT_SHOULDER = 12

        // MediaPipe FaceLandmarker (478-point) inner-face 인덱스.
        // 가로: 양 눈 바깥 코너 (33, 263) 까지 — 귀/뺨 가장자리 제외해 이어폰 가시성 확보.
        // 세로: 눈썹 위 (10) ~ 아랫입술 아래 (17) — 이마/턱은 제외.
        val INNER_FACE_INDICES = intArrayOf(
            33, 133,        // left eye outer/inner corner
            263, 362,       // right eye outer/inner corner
            70, 107,        // left eyebrow outer/inner
            336, 300,       // right eyebrow inner/outer
            1, 4, 168,      // nose tip / bridge
            61, 291,        // mouth corners
            13, 14, 17,     // upper lip / lower lip / below-lip (vertical bound)
            10,             // mid-forehead between brows (top bound)
        )
    }
}
