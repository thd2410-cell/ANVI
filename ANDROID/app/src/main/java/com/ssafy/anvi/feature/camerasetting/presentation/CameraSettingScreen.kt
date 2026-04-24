package com.ssafy.anvi.feature.camerasetting.presentation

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
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.environment.presentation.component.EnvironmentSuccessCard
import com.ssafy.anvi.feature.environment.presentation.component.EnvironmentWarningCard
import com.ssafy.anvi.feature.identity.presentation.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.presentation.component.IdentityFlowTopBar

private enum class CameraSettingUiState {
    Guide,
    Warning,
    Success,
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
) {
    var uiState by remember { mutableStateOf(CameraSettingUiState.Guide) }
    val showGuide = uiState == CameraSettingUiState.Guide

    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        IdentityCameraPreview(modifier = Modifier.fillMaxSize())

        Image(
            painter = painterResource(R.drawable.camera_setting_pose_overlay),
            contentDescription = "카메라 세팅 자세 가이드",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.90f),
        )

        if (showGuide) {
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
                onClick = { uiState = CameraSettingUiState.Warning },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 22.dp)
                    .graphicsLayer { rotationZ = 90f },
            ) {
                Text("AI 자세 교정 시작하기")
            }
        }

        if (uiState == CameraSettingUiState.Warning) {
            EnvironmentWarningCard(
                message = "자세를 교정해주세요.",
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

        if (uiState == CameraSettingUiState.Success) {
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
        }

        if (uiState != CameraSettingUiState.Guide) {
            // AI 판별 전에는 임시 토글 버튼으로 경고/정상 UI를 모두 확인한다.
            Button(
                onClick = {
                    uiState = if (uiState == CameraSettingUiState.Warning) {
                        CameraSettingUiState.Success
                    } else {
                        CameraSettingUiState.Warning
                    }
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 32.dp),
            ) {
                Text("상태 전환")
            }
        }

        IdentityFlowTopBar(
            onBackClick = null,
            onHomeClick = if (uiState == CameraSettingUiState.Success) onCompletedHomeClick else onHomeClick,
            rotateButtons = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = AppSpacing.xlPlus),
        )
    }
}
