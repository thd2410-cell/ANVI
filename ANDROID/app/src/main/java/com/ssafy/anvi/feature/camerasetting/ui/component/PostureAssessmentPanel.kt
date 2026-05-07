package com.ssafy.anvi.feature.camerasetting.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.camerasetting.ui.CameraSettingUiState

/**
 * 사전점검 카메라 세팅 화면의 평가 패널.
 *
 * 카메라 프리뷰 위에 반투명 카드로 떠 있으며, 카메라가 가로 거치된 상황에서 사용자에게 정자세로 보이도록
 * 호출 측에서 graphicsLayer { rotationZ = 90f } 로 회전시켜 배치한다.
 */
@Composable
fun PostureAssessmentPanel(
    state: CameraSettingUiState,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(AppRadius.md))
            .background(Color.White.copy(alpha = 0.94f))
            .padding(AppSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
    ) {
        PostureChecklist(
            examineeUpperOk = state.isExamineeUpperOk,
            laptopOk = state.isLaptopOk,
            stabilityOk = state.isStabilityOk,
        )

        StabilityProgressBar(progress = state.stabilityProgress)

        Text(
            text = state.guideMessage?.text.orEmpty(),
            style = AppTypographyTokens.bodyMedium,
            color = if (state.isReady) AppColors.successText else AppColors.textPrimary,
        )

        PostureNextButton(
            enabled = state.isReady,
            onClick = onNextClick,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun PostureChecklist(
    examineeUpperOk: Boolean,
    laptopOk: Boolean,
    stabilityOk: Boolean,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.smPlus),
    ) {
        ChecklistRow("응시자 상체", examineeUpperOk)
        ChecklistRow("노트북", laptopOk)
        ChecklistRow("3초 안정성", stabilityOk)
    }
}

@Composable
private fun ChecklistRow(label: String, ok: Boolean) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        Text(
            text = if (ok) "✅" else "⬜",
            fontSize = 16.sp,
        )
        Text(
            text = label,
            color = if (ok) AppColors.successText else AppColors.textSecondary,
            style = AppTypographyTokens.bodyMedium,
        )
    }
}

@Composable
private fun StabilityProgressBar(progress: Float) {
    LinearProgressIndicator(
        progress = { progress.coerceIn(0f, 1f) },
        modifier = Modifier
            .fillMaxWidth()
            .height(8.dp)
            .clip(RoundedCornerShape(AppRadius.xs)),
        color = AppColors.primary,
        trackColor = AppColors.progressTrack,
    )
}
