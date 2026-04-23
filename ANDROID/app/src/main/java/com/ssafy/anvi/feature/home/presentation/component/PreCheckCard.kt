package com.ssafy.anvi.feature.home.presentation.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.home.presentation.PreCheckItem

@Composable
fun PreCheckCard(
    item: PreCheckItem,
    modifier: Modifier = Modifier,
    isCompleted: Boolean = false,
    onClick: (() -> Unit)? = null
) {
    Card(
        modifier = modifier
            .height(AppSize.cardHeight)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(AppRadius.lg),
        colors = CardDefaults.cardColors(containerColor = AppColors.surface),
        border = BorderStroke(1.dp, AppColors.cardBorder.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                Box(
                    modifier = Modifier
                        .background(
                            color = AppColors.primaryTint,
                            shape = RoundedCornerShape(AppRadius.sm)
                        )
                        .padding(
                            horizontal = 10.dp,
                            vertical = 6.dp
                        )
                ) {
                    Text(
                        text = item.tag,
                        style = AppTypographyTokens.labelStrong,
                        color = AppColors.primary
                    )
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(AppSize.statusDotSize)
                        .background(
                            color = if (isCompleted) AppColors.controlSuccess else AppColors.controlFill,
                            shape = CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    if (isCompleted) {
                        Text(
                            text = "✓",
                            color = AppColors.textInverse,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = item.title,
                    style = AppTypographyTokens.cardTitle,
                    color = AppColors.textPrimary
                )
                Text(
                    text = item.description,
                    style = AppTypographyTokens.bodySmall,
                    color = AppColors.textSecondary
                )
            }
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE6F1FB, widthDp = 180, heightDp = 220)
@Composable
private fun PreCheckCardPreview() {
    ANVITheme(dynamicColor = false) {
        PreCheckCard(
            item = PreCheckItem(
                tag = "SYS",
                title = "기기 상태 점검",
                description = "네트워크, 카메라, OS 호환성을 빠르게 확인합니다."
            )
        )
    }
}
