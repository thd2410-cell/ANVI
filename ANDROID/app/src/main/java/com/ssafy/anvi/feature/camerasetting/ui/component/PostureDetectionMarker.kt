package com.ssafy.anvi.feature.camerasetting.ui.component

import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.ai.posture.PostureValidator

/**
 * AI 검출 결과를 카메라 AF 브래킷 스타일로 자연스럽게 표시.
 *
 * 사각형 박스 대신 **네 모서리 L자 코너** 만 그려 "여기를 보고 있다" 는 정보만 부드럽게 전달.
 *  - 검출 중 (게이트 미통과) — 흰색 브래킷 + 잔잔한 펄스
 *  - 통과 (게이트 모두 통과) — 초록 브래킷 (정지)
 *
 * 모서리 라벨도 작게 동반 표시 ("응시자" / "노트북").
 */
@Composable
fun PostureDetectionMarker(
    examineeBbox: PostureValidator.BBox?,
    laptopBbox: PostureValidator.BBox?,
    examineePassed: Boolean,
    laptopPassed: Boolean,
    mirrorHorizontally: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val labelTextSizePx = with(density) { 11.sp.toPx() }

    // 검출 중 펄스 알파 (0.55 ~ 1.0)
    val transition = rememberInfiniteTransition(label = "marker-pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "alpha",
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        examineeBbox?.let { bbox ->
            val drawBbox = if (mirrorHorizontally) bbox.mirrorX() else bbox
            val color = if (examineePassed) PassColor else DetectingColor.copy(alpha = pulseAlpha)
            drawCornerBrackets(drawBbox, w, h, color)
            drawLabel("응시자", drawBbox, w, h, color, labelTextSizePx, examineePassed)
        }

        laptopBbox?.let { bbox ->
            val drawBbox = if (mirrorHorizontally) bbox.mirrorX() else bbox
            val color = if (laptopPassed) PassColor else DetectingColor.copy(alpha = pulseAlpha)
            drawCornerBrackets(drawBbox, w, h, color)
            drawLabel("노트북", drawBbox, w, h, color, labelTextSizePx, laptopPassed)
        }
    }
}

/** 정규화 좌표계 [0, 1] 에서 x 축 미러링 — 전면 카메라 (셀카 미러) 표시 보정용. */
private fun PostureValidator.BBox.mirrorX(): PostureValidator.BBox = PostureValidator.BBox(
    xmin = 1f - xmax,
    ymin = ymin,
    xmax = 1f - xmin,
    ymax = ymax,
)

/**
 * bbox 네 모서리에 L 자 코너 브래킷을 그린다.
 * 브래킷 길이는 bbox 짧은 변의 18% 정도 — 짧지도 길지도 않게.
 */
private fun DrawScope.drawCornerBrackets(
    bbox: PostureValidator.BBox,
    w: Float,
    h: Float,
    color: Color,
) {
    val left = bbox.xmin * w
    val top = bbox.ymin * h
    val right = bbox.xmax * w
    val bottom = bbox.ymax * h

    val bboxW = right - left
    val bboxH = bottom - top
    val cornerLen = minOf(bboxW, bboxH) * 0.18f
    val stroke = Stroke(
        width = 6f,
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
    )

    // 좌상
    drawCornerPath(
        color = color,
        h1 = Offset(left, top + cornerLen),
        corner = Offset(left, top),
        h2 = Offset(left + cornerLen, top),
        stroke = stroke,
    )
    // 우상
    drawCornerPath(
        color = color,
        h1 = Offset(right - cornerLen, top),
        corner = Offset(right, top),
        h2 = Offset(right, top + cornerLen),
        stroke = stroke,
    )
    // 좌하
    drawCornerPath(
        color = color,
        h1 = Offset(left, bottom - cornerLen),
        corner = Offset(left, bottom),
        h2 = Offset(left + cornerLen, bottom),
        stroke = stroke,
    )
    // 우하
    drawCornerPath(
        color = color,
        h1 = Offset(right - cornerLen, bottom),
        corner = Offset(right, bottom),
        h2 = Offset(right, bottom - cornerLen),
        stroke = stroke,
    )
}

private fun DrawScope.drawCornerPath(
    color: Color,
    h1: Offset,
    corner: Offset,
    h2: Offset,
    stroke: Stroke,
) {
    val path = Path().apply {
        moveTo(h1.x, h1.y)
        lineTo(corner.x, corner.y)
        lineTo(h2.x, h2.y)
    }
    drawPath(path = path, color = color, style = stroke)
}

/**
 * bbox 좌상단 위에 라벨을 표시. 통과 시 ✓ 마크 부착.
 * 어두운 카메라 배경에서도 읽히도록 그림자 효과 추가.
 */
private fun DrawScope.drawLabel(
    text: String,
    bbox: PostureValidator.BBox,
    w: Float,
    h: Float,
    color: Color,
    textSizePx: Float,
    passed: Boolean,
) {
    val left = bbox.xmin * w
    val top = bbox.ymin * h
    val labelText = if (passed) "$text ✓" else text

    drawContext.canvas.nativeCanvas.drawText(
        labelText,
        left,
        (top - textSizePx * 0.6f).coerceAtLeast(textSizePx),
        android.graphics.Paint().apply {
            this.color = android.graphics.Color.argb(
                (color.alpha * 255).toInt(),
                (color.red * 255).toInt(),
                (color.green * 255).toInt(),
                (color.blue * 255).toInt(),
            )
            this.textSize = textSizePx
            this.isAntiAlias = true
            this.isFakeBoldText = true
            setShadowLayer(4f, 0f, 0f, android.graphics.Color.argb(180, 0, 0, 0))
        },
    )
}

private val PassColor = Color(0xFF2FCB4B)        // success green
private val DetectingColor = Color(0xFFFFFFFF)   // white, 펄스로 알파 변화
