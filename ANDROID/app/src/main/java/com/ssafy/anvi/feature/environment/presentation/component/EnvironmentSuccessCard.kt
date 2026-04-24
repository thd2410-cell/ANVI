package com.ssafy.anvi.feature.environment.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens

@Composable
fun EnvironmentSuccessCard(
    message: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = message,
        style = AppTypographyTokens.bodyMedium,
        color = AppColors.successText,
        textAlign = TextAlign.Center,
        modifier = modifier
            .background(
                // 경고 박스처럼 더 또렷하게 보이도록 진한 성공 컨테이너 토큰을 쓴다.
                color = AppColors.successContainerStrong,
                shape = RoundedCornerShape(AppSpacing.lg),
            )
            .fillMaxWidth()
            .padding(
                horizontal = AppSpacing.lg,
                vertical = AppSpacing.md,
            ),
    )
}
