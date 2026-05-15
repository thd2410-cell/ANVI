package com.ssafy.anvi.feature.home.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.home.ui.component.ExamStartBanner
import com.ssafy.anvi.feature.home.ui.component.HomeAutoSlidingBanner
import com.ssafy.anvi.feature.home.ui.component.PreCheckCard
import kotlinx.coroutines.delay

data class ShortcutItem(
    val badge: String,
    val label: String,
)

data class PreCheckItem(
    val tag: String,
    val title: String,
    val description: String,
)

private val preCheckItems = listOf(
    PreCheckItem("SYS", "기기 상태 점검", "네트워크, 카메라, OS 환경을 확인합니다."),
    PreCheckItem("ID", "신분증 및 얼굴 인증", "본인 확인을 위한 신분증 및 얼굴 인증을 합니다."),
    PreCheckItem("ENV", "주변 환경 촬영", "방해 요소가 없는지 확인하고 시험 공간을 촬영합니다."),
    PreCheckItem("CAM", "카메라 세팅", "시험 중 안정적인 모니터링을 위해 각도를 조정합니다."),
)

private const val HOME_BASE_WIDTH_DP = 480f
private const val HOME_BASE_HEIGHT_DP = 1040f

@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    onExamStartClick: () -> Unit = {},
    showResumeExamButton: Boolean = false,
    onResumeExamClick: () -> Unit = {},
    onDeviceCheckClick: () -> Unit = {},
    onIdentityCardClick: () -> Unit = {},
    onEnvironmentClick: () -> Unit = {},
    onCameraSettingClick: () -> Unit = {},
) {
    val configuration = LocalConfiguration.current
    val screenWidth = configuration.screenWidthDp.toFloat()
    val screenHeight = configuration.screenHeightDp.toFloat()
    val widthScale = screenWidth / HOME_BASE_WIDTH_DP
    val heightScale = screenHeight / HOME_BASE_HEIGHT_DP
    val layoutScale = minOf(widthScale, heightScale)

    // S24+ 기준 비율을 유지하기 위해 홈 화면의 핵심 높이와 여백을 화면 크기에 맞게 함께 조정한다.
    // 배너 하단이 흰 빈 공간까지 더 이어져 보이도록 기준 높이를 조금 다시 키운다.
    val heroHeight = 400.dp * layoutScale
    val heroBottomSheetHeight = AppSize.heroBottomSheetHeight * layoutScale
    val heroBottomSheetOffset = AppSize.heroBottomSheetOffset * layoutScale
    val horizontalPadding = AppSpacing.lg * layoutScale
    val progressHorizontalPadding = AppSpacing.lg * layoutScale
    val progressTopPadding = AppSpacing.xl * layoutScale
    val progressBottomPadding = AppSpacing.section * layoutScale
    val contentTopPadding = AppSize.contentTopPadding * layoutScale
    val contentBottomPadding = AppSize.contentBottomPadding * layoutScale
    val sectionSpacing = AppSpacing.xxl * layoutScale
    val subsectionSpacing = AppSpacing.mdPlus * layoutScale
    // 사전점검 카드 사이 가로·세로 간격을 같은 값으로 통일. 시각적 균형 위해 lg → md.
    val cardSpacing = AppSpacing.md * layoutScale
    val contentOffset = AppSpacing.sm * layoutScale

    // 섹션 제목도 기준 기기 비율에 맞춰 함께 줄고 커지도록 맞춘다.
    val sectionTitleStyle = AppTypographyTokens.sectionTitle.scaled(layoutScale)
    // 시험 시작 배너는 본문과 겹쳐 보이는 비율이 중요해서 오프셋에도 같은 스케일을 적용한다.
    val examBannerOffset = AppSize.examBannerOffset * layoutScale
    var currentBannerIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(currentBannerIndex) {
        // 수동 클릭으로 배너가 바뀐 경우에도 자동 슬라이드 대기 시간을 처음부터 다시 시작한다.
        delay(3_500)
        currentBannerIndex = (currentBannerIndex + 1) % 3
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.surface)
            .navigationBarsPadding(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(heroHeight),
        ) {
            HomeAutoSlidingBanner(
                modifier = Modifier.fillMaxSize(),
                currentIndex = currentBannerIndex,
                scale = layoutScale,
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(heroBottomSheetHeight)
                    .offset(y = heroBottomSheetOffset),
                color = AppColors.surface,
                shape = RoundedCornerShape(
                    topStart = AppRadius.xl,
                    topEnd = AppRadius.xl,
                ),
            ) {}

            BannerProgress(
                currentIndex = currentBannerIndex,
                total = 3,
                scale = layoutScale,
                onIndexClick = { clickedIndex ->
                    // 하단 진행 바를 누르면 해당 인덱스 배너로 바로 이동한다.
                    if (currentBannerIndex != clickedIndex) {
                        currentBannerIndex = clickedIndex
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = progressHorizontalPadding,
                        end = progressHorizontalPadding,
                        top = progressTopPadding,
                        bottom = progressBottomPadding,
                    ),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = contentOffset),
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.surface,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = horizontalPadding,
                            end = horizontalPadding,
                            top = contentTopPadding,
                            bottom = contentBottomPadding,
                    ),
                    verticalArrangement = Arrangement.spacedBy(sectionSpacing),
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(subsectionSpacing),
                    ) {
                        Text(
                            text = "사전 점검",
                            style = sectionTitleStyle,
                            color = AppColors.textPrimary,
                            modifier = Modifier.padding(top = AppSpacing.sm, start = AppSpacing.sm),
                        )

                        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                            val isCompactCard = maxWidth < 360.dp || layoutScale < 0.9f
                            // 4개 카드 height 통일 — requiredHeight 로 PreCheckCard 내부 cardHeight 도 부모 제약도 모두 무시.
                            // layoutScale 곱셈으로 큰 화면/작은 화면 반응형. coerceIn 으로 너무 작거나 큰 값 방지.
                            val unifiedCardHeight = (if (isCompactCard) 140.dp else 150.dp) *
                                layoutScale.coerceIn(0.82f, 1.18f)

                            Column(verticalArrangement = Arrangement.spacedBy(cardSpacing)) {
                                preCheckItems.chunked(2).forEach { rowItems ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(cardSpacing),
                                    ) {
                                        rowItems.forEach { item ->
                                            PreCheckCard(
                                                item = item,
                                                scale = layoutScale,
                                                compact = isCompactCard,
                                                modifier = Modifier
                                                    .weight(1f)
                                                    .requiredHeight(unifiedCardHeight),
                                                onClick = when (item.tag) {
                                                    "SYS" -> onDeviceCheckClick
                                                    "ID" -> onIdentityCardClick
                                                    "ENV" -> onEnvironmentClick
                                                    "CAM" -> onCameraSettingClick
                                                    else -> null
                                                },
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            ExamStartBanner(
                title = if (showResumeExamButton) "진행 중인 시험 입장하기" else "시험 시작하기",
                subtitle = if (showResumeExamButton) {
                    "사전 점검이 완료된 시험으로 다시 입장합니다."
                } else {
                    "QR 코드 또는 URL 링크로 시험에 바로 접속하세요."
                },
                scale = layoutScale,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .offset(y = examBannerOffset),
                onClick = if (showResumeExamButton) onResumeExamClick else onExamStartClick,
            )
        }
    }
}

@Composable
private fun BannerProgress(
    currentIndex: Int,
    total: Int,
    scale: Float = 1f,
    onIndexClick: (Int) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val normalizedScale = scale.coerceIn(0.82f, 1.18f)
    // 진행 바도 화면 크기에 따라 두께와 간격이 같이 변해야 배너 비율이 자연스럽다.
    val progressSpacing = AppSpacing.sm * normalizedScale
    val progressHeight = AppSize.progressHeight * normalizedScale

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(progressSpacing),
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .size(height = progressHeight, width = AppSize.progressWidth)
                    // 각 진행 바도 클릭 가능한 영역으로 만들어 원하는 배너로 이동할 수 있게 한다.
                    .clickable { onIndexClick(index) }
                    .background(
                        color = if (index == currentIndex) AppColors.primary else AppColors.progressTrack,
                        shape = RoundedCornerShape(AppRadius.pill),
                    ),
            )
        }
    }
}

private fun TextStyle.scaled(scale: Float): TextStyle {
    val scaledFontSize = if (fontSize.value.isNaN()) fontSize else (fontSize.value * scale).sp
    return if (lineHeight.value.isNaN()) {
        copy(fontSize = scaledFontSize)
    } else {
        copy(
            fontSize = scaledFontSize,
            lineHeight = (lineHeight.value * scale).sp,
        )
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412, heightDp = 915)
@Composable
private fun HomeScreenPreview() {
    ANVITheme(dynamicColor = false) {
        HomeScreen()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 360, heightDp = 780, name = "Home S24")
@Composable
private fun HomeScreenS24Preview() {
    ANVITheme(dynamicColor = false) {
        HomeScreen()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 480, heightDp = 1040, name = "Home S24+")
@Composable
private fun HomeScreenS24PlusPreview() {
    ANVITheme(dynamicColor = false) {
        HomeScreen()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 600, heightDp = 1280, name = "Home Large")
@Composable
private fun HomeScreenLargePreview() {
    ANVITheme(dynamicColor = false) {
        HomeScreen()
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412, heightDp = 915, name = "Home Resume")
@Composable
private fun HomeScreenResumePreview() {
    ANVITheme(dynamicColor = false) {
        HomeScreen(
            showResumeExamButton = true,
        )
    }
}
