package com.ssafy.anvi.feature.home.presentation.component

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens

@Composable
fun ExamStartBanner(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(AppRadius.pill),
        colors = CardDefaults.cardColors(containerColor = AppColors.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = AppTypographyTokens.bannerTitle,
                    color = AppColors.textInverse
                )
                Text(
                    text = subtitle,
                    style = AppTypographyTokens.bannerBody,
                    color = AppColors.primaryTintSoft
                )
            }

            Box(
                modifier = Modifier
                    .size(AppSize.bannerIconSize)
                    .background(AppColors.textInverse, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                DoorMark(modifier = Modifier.size(AppSize.bannerIconMarkSize))
            }
        }
    }
}

@Composable
private fun DoorMark(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        drawRoundRect(
            color = AppColors.textPrimary,
            topLeft = Offset(size.width * 0.18f, size.height * 0.08f),
            size = Size(size.width * 0.36f, size.height * 0.78f),
            cornerRadius = CornerRadius(10f, 10f),
            style = Stroke(width = 3.4f)
        )
        drawLine(
            color = AppColors.textPrimary,
            start = Offset(size.width * 0.62f, size.height * 0.04f),
            end = Offset(size.width * 0.62f, size.height * 0.96f),
            strokeWidth = 3.4f
        )
        drawLine(
            color = AppColors.textPrimary,
            start = Offset(size.width * 0.05f, size.height * 0.96f),
            end = Offset(size.width * 0.88f, size.height * 0.96f),
            strokeWidth = 3.4f
        )
        drawCircle(
            color = AppColors.textPrimary,
            radius = 2.8f,
            center = Offset(size.width * 0.44f, size.height * 0.47f)
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFE6F1FB, widthDp = 360)
@Composable
private fun ExamStartBannerPreview() {
    ANVITheme(dynamicColor = false) {
        ExamStartBanner(
            title = "시험 시작하기",
            subtitle = "QR 코드 또는 URL 링크로 시험에 접속하세요."
        )
    }
}
