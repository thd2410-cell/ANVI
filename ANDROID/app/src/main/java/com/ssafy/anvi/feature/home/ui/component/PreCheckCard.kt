package com.ssafy.anvi.feature.home.ui.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.home.ui.PreCheckItem

@Composable
fun PreCheckCard(
    item: PreCheckItem,
    modifier: Modifier = Modifier,
    scale: Float = 1f,
    compact: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    // S24+ 기준 카드 높이와 내부 간격을 화면 비율에 맞춰 함께 조정한다.
    val compactCardHeight = 172.dp
    val compactPadding = AppSpacing.md
    val compactContentSpacing = AppSpacing.md
    val compactTextSpacing = AppSpacing.sm
    val normalizedScale = scale.coerceIn(0.82f, 1.18f)
    val baseCardHeight = if (compact) compactCardHeight else AppSize.cardHeight
    val basePadding = if (compact) compactPadding else AppSpacing.lg
    val baseContentSpacing = if (compact) compactContentSpacing else AppSpacing.mdPlus
    val baseTextSpacing = if (compact) compactTextSpacing else AppSpacing.sm

    // 카드 자체 크기와 내부 간격을 S24+ 기준 비율에 맞춰 함께 조정한다.
    val cardHeight = baseCardHeight * normalizedScale
    val contentPadding = basePadding * normalizedScale
    val contentSpacing = baseContentSpacing * normalizedScale
    val textSpacing = baseTextSpacing * normalizedScale
    val titleStyle = AppTypographyTokens.cardTitle
        .copy(fontSize = 20.sp, lineHeight = 28.sp)
        .scaled(normalizedScale)
    val descriptionStyle = AppTypographyTokens.bodySmall
        .copy(fontSize = 15.sp, lineHeight = 22.sp)
        .scaled(normalizedScale)

    Card(
        modifier = modifier
            .height(cardHeight)
            .then(
                if (onClick != null) {
                    Modifier.clickable(onClick = onClick)
                } else {
                    Modifier
                },
            ),
        shape = RoundedCornerShape(AppRadius.lg),
        colors = CardDefaults.cardColors(containerColor = AppColors.surface),
        border = BorderStroke(1.dp, AppColors.cardBorder.copy(alpha = 0.9f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        // 박스 height 는 cardHeight 로 고정되므로 콘텐츠를 박스 가운데 정렬해
        // 글씨 분량 차이로 박스 안 빈 공간 위치가 달라 보이는 인상을 없앤다.
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding),
            verticalArrangement = Arrangement.Center,
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(textSpacing)) {
                Text(
                    text = item.title,
                    style = titleStyle,
                    color = AppColors.textPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = item.description,
                    style = descriptionStyle,
                    color = AppColors.textSecondary,
                    maxLines = if (compact) 2 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

private fun TextStyle.scaled(scale: Float): TextStyle {
    // lineHeight가 없는 스타일은 그대로 유지해서 NaN 크래시를 막는다.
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

@Preview(showBackground = true, backgroundColor = 0xFFE6F1FB, widthDp = 180, heightDp = 220)
@Composable
private fun PreCheckCardPreview() {
    ANVITheme(dynamicColor = false) {
        PreCheckCard(
            item = PreCheckItem(
                tag = "SYS",
                title = "기기 상태 점검",
                description = "네트워크, 카메라, OS 환경을 확인합니다.",
            ),
        )
    }
}
