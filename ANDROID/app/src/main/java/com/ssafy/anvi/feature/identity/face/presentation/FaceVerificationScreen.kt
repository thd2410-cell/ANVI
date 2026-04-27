package com.ssafy.anvi.feature.identity.face.presentation

import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.identity.face.model.FaceVerificationStatus
import com.ssafy.anvi.feature.identity.face.model.FaceVerificationUiState
import com.ssafy.anvi.feature.identity.face.presentation.component.FaceStatusCard
import com.ssafy.anvi.feature.identity.presentation.component.CameraSwitchButton
import com.ssafy.anvi.feature.identity.presentation.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.presentation.component.IdentityFlowTopBar

@Composable
fun FaceVerificationScreen(
    uiState: FaceVerificationUiState,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onCaptureClick: () -> Unit,
    onFrame: (Bitmap, Int, Long) -> Unit, // AI 프레임 분석을 위한 콜백 (타임스탬프 포함)
    modifier: Modifier = Modifier,
) {
    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.surface),
    ) {
        IdentityCameraPreview(
            modifier = Modifier.fillMaxSize(),
            lensFacing = lensFacing,
            onFrame = onFrame, // 분석 콜백 전달
        )

        IdentityFlowTopBar(
            onBackClick = onBackClick,
            onHomeClick = onHomeClick,
            rotateButtons = false,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp),
        )

        // DEBUG: 유사도 수치 모니터링
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 80.dp)
                .background(Color.Black.copy(alpha = 0.6f), RoundedCornerShape(AppRadius.sm))
                .padding(horizontal = AppSpacing.sm, vertical = 4.dp),
        ) {
            Text(
                text = "유사도: ${(uiState.similarityScore * 100).toInt()}%",
                style = AppTypographyTokens.bodySmall,
                color = if (uiState.similarityScore >= 0.90f) Color.Green else Color.Red,
            )
        }

        if (uiState.status == FaceVerificationStatus.READY) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 120.dp)
                    .background(
                        color = Color.Black.copy(alpha = 0.45f),
                        shape = RoundedCornerShape(AppRadius.md),
                    )
                    .padding(
                        horizontal = AppSpacing.mdPlus,
                        vertical = AppSpacing.sm,
                    ),
            ) {
                Text(
                    text = "얼굴을 촬영해 본인 여부를 확인하세요",
                    style = AppTypographyTokens.bodySmall,
                    color = AppColors.textInverse,
                )
            }
        } else {
            FaceStatusCard(
                status = uiState.status,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 120.dp, start = AppSpacing.lg, end = AppSpacing.lg),
            )
        }

        Image(
            painter = painterResource(id = R.drawable.faceguideline),
            contentDescription = "Face guide line",
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.86f),
        )

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = AppSpacing.section)
                .size(58.dp)
                .border(AppStroke.regular, AppColors.surface, CircleShape)
                .background(Color.Transparent, CircleShape)
                .clickable(onClick = onCaptureClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(AppColors.surface, CircleShape),
            )
        }

        CameraSwitchButton(
            onClick = {
                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                    CameraSelector.LENS_FACING_BACK
                } else {
                    CameraSelector.LENS_FACING_FRONT
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = AppSpacing.xxl, bottom = AppSpacing.section),
        )
    }
}
