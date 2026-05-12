package com.ssafy.anvi.feature.camerasetting.ui.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.ai.posture.PostureValidator
import com.ssafy.anvi.feature.monitoring.data.DetectionPalette
import com.ssafy.anvi.feature.monitoring.ui.component.DetectionBoxStyle
import com.ssafy.anvi.feature.monitoring.ui.component.drawDetectionBox

/**
 * 카메라 세팅 화면의 응시자/노트북 검출 박스 표시.
 *
 * 박스 디자인은 시험 진행/주변 환경 촬영과 통일된 풀 사각형 (DetectionBoxOverlay 헬퍼 사용).
 * 통과 여부는 라벨 끝 ✓ 마크로만 표현 — 색은 클래스 식별 색([DetectionPalette]) 그대로.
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
    Canvas(modifier = modifier.fillMaxSize()) {
        val strokePx = DetectionBoxStyle.STROKE_DP.dp.toPx()
        val labelPx = DetectionBoxStyle.LABEL_TEXT_SP.sp.toPx()
        val labelPadPx = DetectionBoxStyle.LABEL_PADDING_DP.dp.toPx()
        val labelCornerPx = DetectionBoxStyle.LABEL_CORNER_DP.dp.toPx()

        examineeBbox?.let { bbox ->
            drawDetectionBox(
                xmin = bbox.xmin, ymin = bbox.ymin, xmax = bbox.xmax, ymax = bbox.ymax,
                color = DetectionPalette.colorFor("examinee"),
                label = if (examineePassed) "응시자 ✓" else "응시자",
                strokeWidthPx = strokePx,
                labelTextSizePx = labelPx,
                labelPaddingPx = labelPadPx,
                labelCornerPx = labelCornerPx,
                mirrorX = mirrorHorizontally,
            )
        }

        laptopBbox?.let { bbox ->
            drawDetectionBox(
                xmin = bbox.xmin, ymin = bbox.ymin, xmax = bbox.xmax, ymax = bbox.ymax,
                color = DetectionPalette.colorFor("laptop"),
                label = if (laptopPassed) "노트북 ✓" else "노트북",
                strokeWidthPx = strokePx,
                labelTextSizePx = labelPx,
                labelPaddingPx = labelPadPx,
                labelCornerPx = labelCornerPx,
                mirrorX = mirrorHorizontally,
            )
        }
    }
}
