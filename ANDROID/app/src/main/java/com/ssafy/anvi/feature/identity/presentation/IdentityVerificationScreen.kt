package com.ssafy.anvi.feature.identity.presentation

import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.feature.identity.presentation.component.CameraSwitchButton
import com.ssafy.anvi.feature.identity.model.GuideStatus
import com.ssafy.anvi.feature.identity.model.IdentityUiState
import com.ssafy.anvi.feature.identity.presentation.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.presentation.component.IdentityFlowTopBar
import com.ssafy.anvi.feature.identity.presentation.component.VerificationFrame

@Composable
fun IdentityVerificationScreen(
    uiState: IdentityUiState,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onShutterClick: () -> Unit,
    onRetakeClick: () -> Unit,
    onCaptureDone: () -> Unit,
    onFrame: (Bitmap, Int, Long) -> Unit, // AI 프레임 분석을 위한 콜백 (타임스탬프 포함)
    modifier: Modifier = Modifier,
) {
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_BACK) }

    Box(modifier = modifier.fillMaxSize()) {
        IdentityCameraPreview(
            modifier = Modifier.fillMaxSize(),
            lensFacing = lensFacing,
            onFrame = onFrame, // 분석 콜백 전달
        )

        IdentityFlowTopBar(
            onBackClick = onBackClick,
            onHomeClick = onHomeClick,
            rotateButtons = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp),
        )

        VerificationFrame(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.70f),
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 28.dp)
                .graphicsLayer { rotationZ = 90f }
                .background(Color(0xCC1D1F24), RoundedCornerShape(10.dp))
                .width(340.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = uiState.guideText,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }


        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = AppSpacing.section)
                .size(58.dp)
                .border(
                    AppStroke.regular, 
                    if (!uiState.isRefreshing) AppColors.surface else Color.Gray.copy(0.5f), 
                    CircleShape
                )
                .background(Color.Transparent, CircleShape)
                .clickable(enabled = !uiState.isRefreshing) {
                    onShutterClick()
                },
            contentAlignment = Alignment.Center,
        ) {
            if (uiState.isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(24.dp),
                    color = AppColors.surface,
                    strokeWidth = 2.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            AppColors.surface, 
                            CircleShape
                        ),
                )
            }
        }

        CameraSwitchButton(
            onClick = {
                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_BACK) {
                    CameraSelector.LENS_FACING_FRONT
                } else {
                    CameraSelector.LENS_FACING_BACK
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = AppSpacing.xxl, bottom = AppSpacing.section),
        )

        // --- 테스트 정보 오버레이 (모드 및 소요 시간) ---
        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 100.dp, start = 20.dp)
                .background(Color(0x99000000), RoundedCornerShape(8.dp))
                .padding(8.dp)
        ) {
            Text(
                text = "Mode: ${uiState.testMode.name}",
                color = Color.Green,
                style = MaterialTheme.typography.labelSmall
            )
            if (uiState.latencyMs > 0) {
                Text(
                    text = "Latency: ${uiState.latencyMs} ms",
                    color = Color.Yellow,
                    style = MaterialTheme.typography.labelSmall
                )
            }
        }

        // 판독 중일 때의 추가 오버레이
        if (uiState.isProcessing) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x44000000)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(color = Color.White)
                    Text(
                        text = "${uiState.testMode.name} 판독 중...",
                        color = Color.White,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
            }
        }
    }
}
