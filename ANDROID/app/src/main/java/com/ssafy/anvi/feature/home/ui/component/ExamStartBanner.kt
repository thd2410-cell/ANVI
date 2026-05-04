package com.ssafy.anvi.feature.home.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens

@Composable
fun ExamStartBanner(
    title: String,
    subtitle: String,
    scale: Float = 1f,
    modifier: Modifier = Modifier,
    onClick: () -> Unit = {}
) {
    // Responsive metrics: 시험 시작 배너의 패딩, 텍스트, 아이콘을 기준 기기 비율에 맞춰 조정한다.
    val normalizedScale = scale.coerceIn(0.82f, 1.18f)
    // 하단 시험 시작 배너도 기준 기기 비율에 맞춰 패딩, 폰트, 아이콘을 같이 조정한다.
    val horizontalPadding = 22.dp * normalizedScale
    val verticalPadding = 14.dp * normalizedScale
    val iconSize = AppSize.bannerIconSize * normalizedScale
    val iconMarkSize = AppSize.bannerIconMarkSize * normalizedScale
    val textSpacing = AppSpacing.xs * normalizedScale
    val titleStyle = AppTypographyTokens.bannerTitle.scaled(normalizedScale)
    val bodyStyle = AppTypographyTokens.bannerBody.scaled(normalizedScale)

    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(AppRadius.pill),
        colors = CardDefaults.cardColors(containerColor = AppColors.primary),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(textSpacing)
            ) {
                Text(
                    text = title,
                    style = titleStyle,
                    color = AppColors.textInverse,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = bodyStyle,
                    color = AppColors.primaryTintSoft,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Box(
                modifier = Modifier
                    .size(iconSize)
                    .background(AppColors.textInverse, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                // 시험 시작 아이콘도 기존 반응형 크기 계산을 그대로 따라가게 한다.
                Image(
                    painter = painterResource(R.drawable.ic_exam_start),
                    contentDescription = null,
                    modifier = Modifier
                        .size(iconMarkSize)
                        // png 여백 차이 때문에 살짝 왼쪽으로 보이는 아이콘을 중앙 쪽으로 보정한다.
                        .offset(x = 2.dp),
                )
            }
        }
    }
}

private fun TextStyle.scaled(scale: Float): TextStyle {
    // Safe scaling: lineHeight가 없는 스타일은 그대로 유지해서 NaN 크래시를 막는다.
    val scaledFontSize = if (fontSize.value.isNaN()) fontSize else (fontSize.value * scale).sp
    // lineHeight 값 자체가 NaN이면 copy에 넘기지 않고 기존 Unspecified 상태를 유지한다.
    return if (lineHeight.value.isNaN()) {
        copy(fontSize = scaledFontSize)
    } else {
        copy(
            fontSize = scaledFontSize,
            lineHeight = (lineHeight.value * scale).sp,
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
