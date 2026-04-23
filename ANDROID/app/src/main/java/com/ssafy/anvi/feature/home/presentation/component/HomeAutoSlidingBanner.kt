package com.ssafy.anvi.feature.home.presentation.component

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.tooling.preview.Preview
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens

data class BannerSlide(
    val title: String,
    val subtitle: String,
    val colors: List<Color>
)

private val bannerSlides = listOf(
    BannerSlide(
        title = "실시간 AI 시험 모니터링",
        subtitle = "응시 환경을 자동 감지하고 이상 상황을 빠르게 확인합니다.",
        colors = listOf(Color(0xFF6AB7FF), Color(0xFF0A3E78))
    ),
    BannerSlide(
        title = "얼굴 인증과 본인 확인",
        subtitle = "시험 시작 전 필요한 인증 절차를 한 화면에서 안내합니다.",
        colors = listOf(Color(0xFF87D7C8), Color(0xFF21466C))
    ),
    BannerSlide(
        title = "환경 점검까지 한 번에",
        subtitle = "카메라와 주변 환경을 점검해 안정적인 응시를 돕습니다.",
        colors = listOf(Color(0xFFFFD57A), Color(0xFF1E5F6B))
    )
)

@Composable
fun HomeAutoSlidingBanner(
    currentIndex: Int,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(AppSpacing.zero))
            .background(AppColors.primaryDark)
    ) {
        AnimatedContent(
            targetState = currentIndex,
            transitionSpec = {
                slideInHorizontally(
                    animationSpec = tween(650),
                    initialOffsetX = { it }
                ) togetherWith slideOutHorizontally(
                    animationSpec = tween(650),
                    targetOffsetX = { -it / 3 }
                )
            },
            label = "home_banner_slider"
        ) { index ->
            val slide = bannerSlides[index]

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(brush = Brush.linearGradient(slide.colors))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Black.copy(alpha = 0.08f),
                                    Color.Black.copy(alpha = 0.44f)
                                )
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            start = AppSpacing.xxl,
                            end = AppSpacing.xxl,
                            top = AppSize.slideTopPadding,
                            bottom = AppSize.slideBottomPadding
                        ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
                ) {
                    Text(
                        text = slide.title,
                        color = AppColors.textInverse,
                        style = AppTypographyTokens.heroTitle
                    )
                    Text(
                        text = slide.subtitle,
                        color = AppColors.textInverse.copy(alpha = 0.92f),
                        style = AppTypographyTokens.heroBody
                    )
                }
            }
        }
    }
}

@Preview(showBackground = true, widthDp = 412, heightDp = 280)
@Composable
private fun HomeAutoSlidingBannerPreview() {
    ANVITheme(dynamicColor = false) {
        HomeAutoSlidingBanner(
            currentIndex = 0,
            modifier = Modifier
                .fillMaxWidth()
                .height(AppSize.bannerPreviewHeight)
        )
    }
}
