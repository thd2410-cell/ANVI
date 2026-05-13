package com.ssafy.anvi.feature.camerasetting.ui.component

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.feature.camerasetting.ui.CameraSettingUiState

@Composable
fun PostureAssessmentPanel(
    state: CameraSettingUiState,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AnimatedVisibility(
            visible = state.isReady,
            enter = fadeIn(animationSpec = tween(durationMillis = 250)),
            exit = fadeOut(animationSpec = tween(durationMillis = 200)),
        ) {
            CompletionBanner(onNextClick = onNextClick)
        }

        AnimatedVisibility(
            visible = !state.isReady,
            enter = fadeIn(animationSpec = tween(durationMillis = 200)),
            exit = fadeOut(animationSpec = tween(durationMillis = 200)),
        ) {
            state.guideMessage?.text?.takeIf { it.isNotEmpty() }?.let { hint ->
                GuideHint(text = hint)
            }
        }

        StatusChipsRow(
            examineeOk = state.isExamineeUpperOk,
            laptopOk = state.isLaptopOk,
            stabilityOk = state.isStabilityOk,
        )
    }
}

@Composable
private fun GuideHint(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(AppRadius.smMd))
            .background(Color.Black.copy(alpha = 0.65f))
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.smPlus),
    ) {
        Text(
            text = text,
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
        )
    }
}

@Composable
private fun StatusChipsRow(
    examineeOk: Boolean,
    laptopOk: Boolean,
    stabilityOk: Boolean,
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(AppRadius.lg))
            .background(Color.Black.copy(alpha = 0.55f))
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        StatusChip("응시자", examineeOk)
        StatusChip("노트북", laptopOk)
        StatusChip("안정성", stabilityOk)
    }
}

@Composable
private fun StatusChip(label: String, ok: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        StatusDot(ok = ok)
        Text(
            text = label,
            color = if (ok) AppColors.controlSuccess else Color.White.copy(alpha = 0.85f),
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}

@Composable
private fun StatusDot(ok: Boolean) {
    Box(
        modifier = Modifier.size(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (ok) {
            Box(
                modifier = Modifier
                    .size(14.dp)
                    .background(AppColors.controlSuccess, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "✓",
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        } else {
            PulsingDot(color = AppColors.primary, size = 10.dp)
        }
    }
}

@Composable
private fun PulsingDot(color: Color, size: Dp) {
    val transition = rememberInfiniteTransition(label = "posture-pulse")
    val alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 800),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse-alpha",
    )
    Box(
        modifier = Modifier
            .size(size)
            .background(color.copy(alpha = alpha), CircleShape),
    )
}

@Composable
private fun CompletionBanner(onNextClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(AppRadius.md))
            .background(AppColors.controlSuccess)
            .clickable(onClick = onNextClick)
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.smPlus),
    ) {
        Text(
            text = "자세교정 완료",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
}
