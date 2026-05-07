package com.ssafy.anvi.feature.camerasetting.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import com.ssafy.anvi.feature.camerasetting.ui.component.PostureAssessmentPanel
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar

/**
 * 화면이 진행되는 단계.
 *  - Guide: 자세 안내 + "AI 자세 교정 시작하기" 버튼 노출 (VM 추론 미가동)
 *  - Detecting: 추론 가동 중 — PostureAssessmentPanel 이 화면에 노출되며 다음 버튼 활성화 여부를 결정
 */
private enum class CameraSettingPhase {
    Guide,
    Detecting,
}

private object CameraSettingLayout {
    val panelEndPadding = 18.dp
    val panelOffsetX = (-32).dp
    val panelOffsetY = 6.dp
    val panelWidth = 320.dp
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

        // 정석 자세 참고 이미지 — Story 4 AC: 항상 화면에 표시 (Guide / Detecting 두 phase 모두 노출).
        Image(
            painter = painterResource(R.drawable.posture_reference),
            contentDescription = "정석 자세 참고 이미지",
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
            PostureAssessmentPanel(
                state = uiState,
                onNextClick = onCompletedHomeClick,
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = CameraSettingLayout.panelEndPadding)
                    .offset(
                        x = CameraSettingLayout.panelOffsetX,
                        y = CameraSettingLayout.panelOffsetY,
                    )
                    .graphicsLayer { rotationZ = 90f }
                    .width(CameraSettingLayout.panelWidth),
            )
        }

        IdentityFlowTopBar(
            onBackClick = null,
            onHomeClick = onHomeClick,
            rotateButtons = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = AppSpacing.xlPlus),
        )
    }
}
