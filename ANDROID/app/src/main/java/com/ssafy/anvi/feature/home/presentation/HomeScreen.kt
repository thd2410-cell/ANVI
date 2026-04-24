package com.ssafy.anvi.feature.home.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.home.presentation.component.ExamStartBanner
import com.ssafy.anvi.feature.home.presentation.component.HomeAutoSlidingBanner
import com.ssafy.anvi.feature.home.presentation.component.PreCheckCard
import kotlinx.coroutines.delay

data class ShortcutItem(
    val badge: String,
    val label: String
)

data class PreCheckItem(
    val tag: String,
    val title: String,
    val description: String
)

private val preCheckItems = listOf(
    PreCheckItem("SYS", "기기 상태 점검", "네트워크, 카메라, OS 환경을 확인합니다."),
    PreCheckItem("ID", "신분증 및 얼굴 인증", "본인 확인을 위한 얼굴 정보와 신분증 정보를 등록합니다."),
    PreCheckItem("ENV", "주변 환경 촬영", "방해 요소가 없는지 확인하고 시험 공간을 촬영합니다."),
    PreCheckItem("CAM", "카메라 세팅", "시험 중 안정적인 모니터링을 위해 각도를 조정합니다.")
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HomeScreen(
    modifier: Modifier = Modifier,
    isDeviceCheckCompleted: Boolean = false,
    isIdentityCheckCompleted: Boolean = false,
    isEnvironmentCheckCompleted: Boolean = false,
    isCameraSettingCompleted: Boolean = false,
    onExamStartClick: () -> Unit = {},
    onDeviceCheckClick: () -> Unit = {},
    onIdentityCardClick: () -> Unit = {},
    onEnvironmentClick: () -> Unit = {},
    onCameraSettingClick: () -> Unit = {},
) {
    val scrollState = rememberScrollState()
    var currentBannerIndex by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(3_500)
            currentBannerIndex = (currentBannerIndex + 1) % 3
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.surface)
            .verticalScroll(scrollState)
            .navigationBarsPadding()
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(AppSize.heroHeight)
        ) {
            HomeAutoSlidingBanner(
                modifier = Modifier.fillMaxSize(),
                currentIndex = currentBannerIndex
            )

            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .height(AppSize.heroBottomSheetHeight)
                    .offset(y = AppSize.heroBottomSheetOffset),
                color = AppColors.surface,
                shape = RoundedCornerShape(
                    topStart = AppRadius.xl,
                    topEnd = AppRadius.xl
                )
            ) {}

            BannerProgress(
                currentIndex = currentBannerIndex,
                total = 3,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(
                        start = AppSpacing.lg,
                        end = AppSpacing.lg,
                        top = AppSpacing.xl,
                        bottom = AppSpacing.section
                    )
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = AppSpacing.sm)
        ) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = AppColors.surface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(
                            start = AppSpacing.lg,
                            end = AppSpacing.lg,
                            top = AppSize.contentTopPadding,
                            bottom = AppSize.contentBottomPadding
                        ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xxl)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.mdPlus)
                    ) {
                        Text(
                            text = "사전 점검",
                            style = AppTypographyTokens.sectionTitle,
                            color = AppColors.textPrimary
                        )

                        FlowRow(
                            maxItemsInEachRow = 2,
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.lg),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
                        ) {
                            preCheckItems.forEach { item ->
                                PreCheckCard(
                                    item = item,
                                    modifier = Modifier.fillMaxWidth(0.48f),
                                    // 홈의 사전 점검 카드는 태그별 완료 상태를 각각 반영한다.
                                    isCompleted = when (item.tag) {
                                        "SYS" -> isDeviceCheckCompleted
                                        "ID" -> isIdentityCheckCompleted
                                        "ENV" -> isEnvironmentCheckCompleted
                                        "CAM" -> isCameraSettingCompleted
                                        else -> false
                                    },
                                    onClick = when (item.tag) {
                                        "SYS" -> onDeviceCheckClick
                                        "ID" -> onIdentityCardClick
                                        // 홈의 주변 환경 촬영 카드를 누르면 환경 점검 화면으로 이동한다.
                                        "ENV" -> onEnvironmentClick
                                        // CAM 카드를 누르면 카메라 세팅 화면으로 이동한다.
                                        "CAM" -> onCameraSettingClick
                                        else -> null
                                    }
                                )
                            }
                        }
                    }
                }
            }

            ExamStartBanner(
                title = "시험 시작하기",
                subtitle = "QR 코드 또는 URL 링크로 시험에 바로 접속하세요.",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.lg)
                    .offset(y = AppSize.examBannerOffset),
                onClick = onExamStartClick
            )
        }
    }
}

@Composable
private fun BannerProgress(
    currentIndex: Int,
    total: Int,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        repeat(total) { index ->
            Box(
                modifier = Modifier
                    .weight(1f)
                    .size(height = AppSize.progressHeight, width = AppSize.progressWidth)
                    .background(
                        color = if (index == currentIndex) {
                            AppColors.primary
                        } else {
                            AppColors.progressTrack
                        },
                        shape = RoundedCornerShape(AppRadius.pill)
                    )
            )
        }
    }
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412, heightDp = 915)
@Composable
private fun HomeScreenPreview() {
    ANVITheme(dynamicColor = false) {
        HomeScreen()
    }
}
