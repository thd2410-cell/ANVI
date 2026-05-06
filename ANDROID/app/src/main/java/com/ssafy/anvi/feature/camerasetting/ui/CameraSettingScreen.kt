package com.ssafy.anvi.feature.camerasetting.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.surroundings.ui.component.EnvironmentSuccessCard
import com.ssafy.anvi.feature.surroundings.ui.component.EnvironmentWarningCard
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar

/**
 * 화면이 진행되는 단계.
 *  - Guide: 자세 안내 + "AI 자세 교정 시작하기" 버튼 노출 (VM 추론 미가동)
 *  - Detecting: 추론 가동 중 — VM 의 isReady 가 화면 상태(경고/성공)를 결정
 */
private enum class CameraSettingPhase {
    Guide,
    Detecting,
}

private object CameraSettingLayout {
    val statusEndPadding = 18.dp
    val statusOffsetX = (-32).dp
    val statusOffsetY = 6.dp
}

@Composable
fun CameraSettingScreen(
    onHomeClick: () -> Unit,
    onCompletedHomeClick: () -> Unit,
    viewModel: CameraSettingViewModel = viewModel(),
) {
    var phase by remember { mutableStateOf(CameraSettingPhase.Guide) }
    val uiState by viewModel.uiState.collectAsState()

    // 화면 떠날 때 VM 카운터/잠금 상태 초기화 — 재진입 시 다시 검증해야 함 (Story 5 의 AC).
    DisposableEffect(Unit) {
        onDispose { viewModel.reset() }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        IdentityCameraPreview(
            modifier = Modifier.fillMaxSize(),
            onFrame = { bitmap, rotation, _ ->
                viewModel.onFrame(bitmap, rotation)
            },
        )

        Image(
            painter = painterResource(R.drawable.camera_setting_pose_overlay),
            contentDescription = "카메라 세팅 자세 가이드",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.90f),
        )

        if (phase == CameraSettingPhase.Guide) {
            Text(
                text = "응시의 편차가 없게 바른 자세를 취한 후 눈높이, PC 화면이 잘 보이고 웹캠 카메라 높이와 각도를 맞춰주세요.",
                style = AppTypographyTokens.bodyStrong,
                color = AppColors.textInverse,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 92.dp)
                    .graphicsLayer { rotationZ = 90f }
                    .width(340.dp),
            )

            Button(
                onClick = {
                    phase = CameraSettingPhase.Detecting
                    viewModel.start()
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 22.dp)
                    .graphicsLayer { rotationZ = 90f },
            ) {
                Text("AI 자세 교정 시작하기")
            }
        }

        if (phase == CameraSettingPhase.Detecting) {
            if (uiState.isReady) {
                EnvironmentSuccessCard(
                    message = "카메라 세팅이 잘 되었습니다.",
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = CameraSettingLayout.statusEndPadding)
                        .offset(
                            x = CameraSettingLayout.statusOffsetX,
                            y = CameraSettingLayout.statusOffsetY,
                        )
                        .graphicsLayer { rotationZ = 90f }
                        .width(260.dp),
                )
            } else {
                EnvironmentWarningCard(
                    message = uiState.guideMessage?.text ?: "자세를 교정해주세요.",
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = CameraSettingLayout.statusEndPadding)
                        .offset(
                            x = CameraSettingLayout.statusOffsetX,
                            y = CameraSettingLayout.statusOffsetY,
                        )
                        .graphicsLayer { rotationZ = 90f }
                        .width(260.dp),
                )
            }

            // Story 2 검증용 디버그 오버레이 — Story 4 에서 정식 체크리스트/프로그레스 바로 교체된다.
            DebugStabilityOverlay(
                progress = uiState.stabilityProgress,
                seconds = uiState.stabilitySeconds,
                isReady = uiState.isReady,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
            )
        }

        IdentityFlowTopBar(
            onBackClick = null,
            onHomeClick = if (uiState.isReady) onCompletedHomeClick else onHomeClick,
            rotateButtons = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = AppSpacing.xlPlus),
        )
    }
}

@Composable
private fun DebugStabilityOverlay(
    progress: Float,
    seconds: Float,
    isReady: Boolean,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0x99000000))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = "안정성 ${"%.1f".format(seconds)} / 3.0s · ${"%.0f".format(progress * 100)}% · isReady=$isReady",
            color = Color.White,
            style = AppTypographyTokens.bodyStrong,
        )
    }
}
