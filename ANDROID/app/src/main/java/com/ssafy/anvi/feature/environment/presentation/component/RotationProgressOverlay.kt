package com.ssafy.anvi.feature.environment.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.environment.presentation.EnvironmentScanUiState
import com.ssafy.anvi.feature.environment.sensor.Direction
import com.ssafy.anvi.feature.environment.sensor.RotationTracker.Companion.MAX_SNAPSHOTS

private val RingSize = 220.dp
private val RingStroke = 14.dp
private val RingTrack = Color(0x55FFFFFF)
private val RingProgress = Color(0xFF7EE6BA)
private val RingWarning = Color(0xFFFFB74D)
private val PanelBg = Color(0xCC1D1F24)

/**
 * 캡처 화면 카메라 프리뷰 위에 얹는 진행 가이드 오버레이.
 *
 * **구성**
 * - 상단 패널: 상태별 안내 텍스트 (천천히 돌아주세요 / 너무 빠릅니다 / 완료 등)
 * - 우상단 패널: 스냅샷 진행 카운터 "📸 N/12"
 * - 중앙 원형 진행 링: 0~360° 회전 진행도. 경고 상태에선 오렌지로 변색.
 * - 중앙 텍스트: % + "${degrees}° / 360°"
 * - 방향 칩: 자동 감지된 회전 방향 (시계/반시계)
 *
 * 진행 누적은 RotationTracker 가 책임지고 본 컴포넌트는 시각화만 담당.
 */
@Composable
fun RotationProgressOverlay(
    state: EnvironmentScanUiState,
    modifier: Modifier = Modifier,
) {
    val statusText = resolveStatusText(state)
    val statusColor = resolveStatusColor(state)
    val progressColor =
        if (state.tooFast || state.reverseWarning || state.unstable || state.tooQuickWarning)
            RingWarning else RingProgress

    Box(modifier = modifier.fillMaxSize()) {

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp)
                .background(PanelBg, RoundedCornerShape(AppRadius.sm))
                .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
        ) {
            Text(
                text = statusText,
                style = AppTypographyTokens.bodyMedium,
                color = statusColor,
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 96.dp, end = AppSpacing.lg)
                .background(PanelBg, RoundedCornerShape(AppRadius.sm))
                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.smPlus),
        ) {
            Text(
                text = "📸 ${state.capturedSnapshots}/$MAX_SNAPSHOTS",
                style = AppTypographyTokens.bodySmall,
                color = AppColors.textInverse,
            )
        }

        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            Box(modifier = Modifier.size(RingSize), contentAlignment = Alignment.Center) {
                ProgressRing(
                    progress = state.progress,
                    progressColor = progressColor,
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${(state.progress * 100).toInt()}%",
                        style = AppTypographyTokens.sectionTitle,
                        color = AppColors.textInverse,
                    )
                    Text(
                        text = "${state.degrees}° / 360°",
                        style = AppTypographyTokens.bodySmall,
                        color = AppColors.textInverse,
                    )
                }
            }

            state.direction?.let { direction ->
                Row(
                    modifier = Modifier
                        .background(PanelBg, RoundedCornerShape(AppRadius.pill))
                        .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.smPlus),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (direction == Direction.CW) "↻" else "↺",
                        style = AppTypographyTokens.bodyStrong,
                        color = AppColors.textInverse,
                    )
                    Text(
                        text = if (direction == Direction.CW) "시계 방향" else "반시계 방향",
                        style = AppTypographyTokens.bodySmall,
                        color = AppColors.textInverse,
                    )
                }
            }
        }
    }
}

@Composable
private fun ProgressRing(
    progress: Float,
    progressColor: Color,
) {
    Canvas(modifier = Modifier.size(RingSize)) {
        val strokeWidthPx = RingStroke.toPx()
        val arcSize = Size(size.width - strokeWidthPx, size.height - strokeWidthPx)
        val topLeft = Offset(strokeWidthPx / 2f, strokeWidthPx / 2f)

        drawArc(
            color = RingTrack,
            startAngle = -90f,
            sweepAngle = 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidthPx),
        )
        drawArc(
            color = progressColor,
            startAngle = -90f,
            sweepAngle = (progress.coerceIn(0f, 1f)) * 360f,
            useCenter = false,
            topLeft = topLeft,
            size = arcSize,
            style = Stroke(width = strokeWidthPx),
        )
    }
}

private fun resolveStatusText(state: EnvironmentScanUiState): String = when {
    !state.sensorAvailable -> "이 기기는 회전 센서를 지원하지 않아요"
    state.isComplete -> "주변 환경 촬영 완료 ✓"
    state.tooQuickWarning -> "너무 빠릅니다. 직접 한 바퀴 천천히 돌아주세요"
    state.tooFast -> "조금 천천히 돌아주세요"
    state.reverseWarning -> "처음 방향으로 다시 돌아가세요"
    state.unstable -> "기기를 수평으로 유지해 주세요"
    state.justReset -> "방향이 바뀌어 다시 시작합니다"
    state.direction == null -> "한 방향으로 천천히 한 바퀴 돌아주세요"
    else -> "잘하고 있어요! ${state.degrees}° 진행"
}

private fun resolveStatusColor(state: EnvironmentScanUiState): Color = when {
    state.isComplete -> AppColors.successText
    state.tooQuickWarning || state.tooFast || state.reverseWarning -> RingWarning
    else -> AppColors.textInverse
}
