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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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

/**
 * 사전점검 카메라 세팅 화면의 미니멀 평가 패널.
 *
 * 자세 교정 시야를 가리지 않도록 작은 칩 3개만 노출:
 *  - 미통과: 펄스 도트 (AI 측정 중)
 *  - 통과: 초록 체크
 * 3 가지 모두 통과 시 상단에 "자세교정 완료" 배너가 추가로 표시된다.
 *
 * 카메라가 가로 거치된 상황에서 정자세로 보이도록 호출 측에서 graphicsLayer { rotationZ = 90f } 회전.
 */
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
        // 모두 통과 시 상단 배너로 노출 (페이드 인/아웃)
        AnimatedVisibility(
            visible = state.isReady,
            enter = fadeIn(animationSpec = tween(durationMillis = 250)),
            exit = fadeOut(animationSpec = tween(durationMillis = 200)),
        ) {
            CompletionBanner(onNextClick = onNextClick)
        }

        // 미통과 시 우선순위 한 줄 가이드 멘트 (PostureGuide 가 결정)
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

/** 0.3 ~ 1.0 알파를 왕복하는 펄스 점. AI 분석 중임을 시각적으로 알린다. */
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
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.smPlus),
    ) {
        Text(
            text = "자세교정 완료",
            color = Color.White,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold,
        )
    }
    // 클릭 핸들러는 향후 NextButton 통합 시 사용. 현재는 상단 홈 버튼이 onCompletedHomeClick 으로
    // 동작하므로 별도 클릭 영역 없이 배너로만 표시.
}
