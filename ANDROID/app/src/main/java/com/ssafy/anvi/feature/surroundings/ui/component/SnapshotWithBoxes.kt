package com.ssafy.anvi.feature.surroundings.ui.component

import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.feature.monitoring.data.DetectionPalette
import com.ssafy.anvi.feature.monitoring.ui.component.DetectionBoxStyle
import com.ssafy.anvi.feature.monitoring.ui.component.drawDetectionBox
import com.ssafy.anvi.feature.surroundings.ui.SnapshotAnalysis

private val DangerColor = Color(0xFFFF5A5A)
private val SafeColor = Color(0xFF7EE6BA)

/**
 * 한 장의 스냅샷 위에 YOLO 검출 bbox를 오버레이로 그리는 결과 그리드 셀.
 *
 * **색상 규칙**
 * - 셀 테두리: 위반 1건 이상이면 빨강, 아니면 초록
 * - bbox 색상: 클래스가 부정 행위 그룹(ANVI_CHEATING_CLASS_IDS)이면 빨강, 아니면 초록
 *
 * **표시 정보**
 * - 좌상단: 캡처 각도 라벨 ("30°")
 * - 우상단: 위반 시 "N건 감지" 빨간 배지
 *
 * @param analysis 미리 분석된 스냅샷 + 검출 결과 (bitmap은 jpegBytes에서 디코드)
 */
@Composable
fun SnapshotWithBoxes(
    analysis: SnapshotAnalysis,
    modifier: Modifier = Modifier,
) {
    val bitmap = remember(analysis.snapshot) {
        BitmapFactory.decodeByteArray(
            analysis.snapshot.jpegBytes, 0, analysis.snapshot.jpegBytes.size
        ).also {
            Log.d(
                "EnvScan",
                "decode ${analysis.snapshot.degree}° → ${it?.width}x${it?.height}, bytes=${analysis.snapshot.jpegBytes.size}"
            )
        }
    }
    val borderColor = if (analysis.hasCheating) DangerColor else SafeColor

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF1D1F24))
            .border(2.dp, borderColor, RoundedCornerShape(12.dp)),
    ) {
        if (bitmap != null) {
            Image(
                bitmap = bitmap.asImageBitmap(),
                contentDescription = "snapshot at ${analysis.snapshot.degree}°",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokePx = DetectionBoxStyle.STROKE_DP.dp.toPx()
                val labelPx = DetectionBoxStyle.LABEL_TEXT_SP.sp.toPx()
                val labelPadPx = DetectionBoxStyle.LABEL_PADDING_DP.dp.toPx()
                val labelCornerPx = DetectionBoxStyle.LABEL_CORNER_DP.dp.toPx()
                analysis.detections.forEach { d ->
                    val score = (d.score * 100).toInt()
                    drawDetectionBox(
                        xmin = d.xmin, ymin = d.ymin, xmax = d.xmax, ymax = d.ymax,
                        color = DetectionPalette.colorFor(d.className),
                        label = "${DetectionPalette.koreanLabel(d.className)} ${score}%",
                        strokeWidthPx = strokePx,
                        labelTextSizePx = labelPx,
                        labelPaddingPx = labelPadPx,
                        labelCornerPx = labelCornerPx,
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(6.dp)
                .background(Color(0xCC000000), RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp),
        ) {
            Text(
                text = "${analysis.snapshot.degree}°",
                color = Color.White,
                fontSize = 11.sp,
            )
        }

        if (analysis.hasCheating) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(6.dp)
                    .background(DangerColor, RoundedCornerShape(6.dp))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "${analysis.cheatingDetections.size}건 감지",
                    color = Color.White,
                    fontSize = 11.sp,
                )
            }
        }
    }
}
