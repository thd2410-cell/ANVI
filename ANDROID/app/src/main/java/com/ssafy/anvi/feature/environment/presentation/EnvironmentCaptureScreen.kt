package com.ssafy.anvi.feature.environment.presentation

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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.environment.presentation.component.EnvironmentPhoneDetectedCard
import com.ssafy.anvi.feature.environment.presentation.component.EnvironmentSuccessCard
import com.ssafy.anvi.feature.environment.presentation.component.EnvironmentWarningCard
import com.ssafy.anvi.feature.identity.presentation.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.presentation.component.IdentityFlowTopBar

private object EnvironmentCaptureLayout {
    val overlayEndPadding = 28.dp
    val statusOffsetX = (-180).dp
    val statusOffsetY = 10.dp
    val detectedCardOffsetX = (-92).dp
    val detectedCardOffsetY = 172.dp
}

private const val STATE_IDLE = 0
private const val STATE_WARNING = 1
private const val STATE_SUCCESS = 2

@Composable
fun EnvironmentCaptureScreen(
    onHomeClick: () -> Unit,
    onCompletedHomeClick: () -> Unit,
) {
    var statusState by remember { mutableIntStateOf(STATE_IDLE) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.surface),
    ) {
        IdentityCameraPreview(modifier = Modifier.fillMaxSize())

        IdentityFlowTopBar(
            onBackClick = null,
            onHomeClick = if (statusState == STATE_SUCCESS) onCompletedHomeClick else onHomeClick,
            rotateButtons = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = AppSpacing.xlPlus),
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = EnvironmentCaptureLayout.overlayEndPadding)
                .graphicsLayer { rotationZ = 90f }
                .background(Color(0xCC1D1F24), RoundedCornerShape(AppRadius.sm))
                .width(280.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = "주변 환경을 촬영해 주세요",
                style = AppTypographyTokens.bodySmall,
                color = AppColors.textInverse,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Button(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 34.dp),
            onClick = {
                statusState = when (statusState) {
                    STATE_IDLE -> STATE_WARNING
                    STATE_WARNING -> STATE_SUCCESS
                    else -> STATE_SUCCESS
                }
            },
        ) {
            Text("다음 단계")
        }

        if (statusState == STATE_WARNING) {
            EnvironmentWarningCard(
                message = "주변 환경을 다시 정리해주세요.",
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = EnvironmentCaptureLayout.overlayEndPadding)
                    .offset(
                        x = EnvironmentCaptureLayout.statusOffsetX,
                        y = EnvironmentCaptureLayout.statusOffsetY,
                    )
                    .graphicsLayer { rotationZ = 90f }
                    .width(280.dp),
            )

            // 경고 상태일 때만 감지 대상 강조 박스를 함께 노출한다.
            EnvironmentPhoneDetectedCard(
                label = "휴대폰",
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = EnvironmentCaptureLayout.overlayEndPadding)
                    .offset(
                        x = EnvironmentCaptureLayout.detectedCardOffsetX,
                        y = EnvironmentCaptureLayout.detectedCardOffsetY,
                    ),
            )
        }

        if (statusState == STATE_SUCCESS) {
            EnvironmentSuccessCard(
                message = "주변 환경이 잘 정리되었습니다.",
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = EnvironmentCaptureLayout.overlayEndPadding)
                    .offset(
                        x = EnvironmentCaptureLayout.statusOffsetX,
                        y = EnvironmentCaptureLayout.statusOffsetY,
                    )
                    .graphicsLayer { rotationZ = 90f }
                    .width(280.dp),
            )
        }
    }
}
