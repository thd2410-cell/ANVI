package com.ssafy.anvi.feature.identity.ui.face

import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.identity.model.FaceVerificationStatus
import com.ssafy.anvi.feature.identity.model.FaceVerificationUiState
import com.ssafy.anvi.feature.identity.ui.face.component.FaceDebugPanel
import com.ssafy.anvi.feature.identity.ui.face.component.FaceGuidanceText
import com.ssafy.anvi.feature.identity.ui.face.component.FaceStatusCard
import com.ssafy.anvi.feature.identity.ui.component.CameraSwitchButton
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar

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

        FaceDebugPanel(
            uiState = uiState,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 80.dp, end = AppSpacing.lg)
                .fillMaxWidth(0.55f),
        )

        // 표준 생체 인식 UX 의 세로 타원 가이드. 얼굴이 가이드 안에 들어오게 안내.
        // 모든 게이트 통과 후 매칭 단계 진입 시 초록색으로 변경되어 시각 피드백 제공.
        val ovalColor = if (uiState.acceptedFrames > 0 && uiState.rejectReason == null) {
            Color(0xFF4CD964)  // 초록 — 정상 누적 중
        } else {
            Color.White.copy(alpha = 0.85f)
        }
        Canvas(
            modifier = Modifier
                .align(Alignment.Center)
                .offset(y = (-30).dp)
                .fillMaxWidth(0.68f)
                .aspectRatio(0.72f),
        ) {
            drawOval(
                color = ovalColor,
                style = Stroke(width = 5.dp.toPx()),
            )
        }

        FaceGuidanceText(
            uiState = uiState,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 130.dp, start = AppSpacing.lg, end = AppSpacing.lg),
        )

        if (uiState.status == FaceVerificationStatus.MISMATCH) {
            FaceStatusCard(
                status = uiState.status,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 200.dp, start = AppSpacing.lg, end = AppSpacing.lg),
            )
        }

        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = AppSpacing.section)
                .size(72.dp)
                .border(AppStroke.regular, AppColors.surface, CircleShape)
                .background(Color.Transparent, CircleShape)
                .clickable(onClick = onCaptureClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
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
