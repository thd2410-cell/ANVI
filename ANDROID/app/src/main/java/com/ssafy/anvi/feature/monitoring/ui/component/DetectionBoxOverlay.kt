package com.ssafy.anvi.feature.monitoring.ui.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas

/**
 * 시험 진행 / 카메라 세팅 / 주변 환경 촬영 세 화면이 공유하는 박스 시각화 토큰.
 *
 * 두께·라벨 폰트는 화면 크기 무관하게 통일된 시인성을 위해 dp/sp → px 환산 후 사용한다.
 * 호출처가 LocalDensity 로 변환해서 넘긴다.
 */
object DetectionBoxStyle {
    const val STROKE_DP = 1.5f
    const val LABEL_TEXT_SP = 12f
    const val LABEL_PADDING_DP = 4f
    const val LABEL_CORNER_DP = 4f
}

/**
 * 정규화 좌표 [0~1] bbox 를 캔버스에 풀 사각형 + 라벨 chip 으로 그린다.
 *
 * @param xmin/ymin/xmax/ymax 정규화 좌표
 * @param color 박스/라벨 배경 색 ([DetectionPalette] 값 권장)
 * @param label 라벨 텍스트 (예: "휴대폰 87%"). null/blank 면 라벨 생략
 * @param strokeWidthPx 박스 stroke 두께 (px). 호출처가 dp → px 환산해 전달
 * @param labelTextSizePx 라벨 폰트 크기 (px)
 * @param labelPaddingPx 라벨 chip 내부 padding (px)
 * @param labelCornerPx 라벨 chip 모서리 둥글기 (px)
 * @param mirrorX 전면 카메라처럼 좌우 반전 보정이 필요할 때 true
 */
fun DrawScope.drawDetectionBox(
    xmin: Float,
    ymin: Float,
    xmax: Float,
    ymax: Float,
    color: Color,
    label: String?,
    strokeWidthPx: Float,
    labelTextSizePx: Float,
    labelPaddingPx: Float,
    labelCornerPx: Float,
    mirrorX: Boolean = false,
) {
    val w = size.width
    val h = size.height

    val left = if (mirrorX) (1f - xmax) * w else xmin * w
    val right = if (mirrorX) (1f - xmin) * w else xmax * w
    val top = ymin * h
    val bottom = ymax * h

    drawRect(
        color = color,
        topLeft = Offset(left, top),
        size = Size((right - left).coerceAtLeast(0f), (bottom - top).coerceAtLeast(0f)),
        style = Stroke(width = strokeWidthPx),
    )

    if (label.isNullOrBlank()) return

    val textPaint = android.graphics.Paint().apply {
        this.color = android.graphics.Color.WHITE
        textSize = labelTextSizePx
        isAntiAlias = true
        isFakeBoldText = true
    }
    val bgPaint = android.graphics.Paint().apply {
        this.color = android.graphics.Color.argb(
            (color.alpha * 255).toInt(),
            (color.red * 255).toInt(),
            (color.green * 255).toInt(),
            (color.blue * 255).toInt(),
        )
        isAntiAlias = true
    }

    val textWidth = textPaint.measureText(label)
    val textHeight = textPaint.descent() - textPaint.ascent()
    val chipW = textWidth + labelPaddingPx * 2
    val chipH = textHeight + labelPaddingPx * 2

    // 라벨 chip 은 박스 좌상단 외부에 부착 (위에 공간 부족하면 박스 안쪽 상단으로 fallback)
    val chipLeft = left
    val chipTop = if (top - chipH >= 0f) top - chipH else top
    val chipRight = (chipLeft + chipW).coerceAtMost(w)
    val chipBottom = chipTop + chipH

    drawContext.canvas.nativeCanvas.apply {
        val rect = android.graphics.RectF(chipLeft, chipTop, chipRight, chipBottom)
        drawRoundRect(rect, labelCornerPx, labelCornerPx, bgPaint)
        drawText(
            label,
            chipLeft + labelPaddingPx,
            chipBottom - labelPaddingPx - textPaint.descent(),
            textPaint,
        )
    }
}
