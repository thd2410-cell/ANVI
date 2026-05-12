package com.ssafy.anvi.feature.identity.ui.face

import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.identity.model.FaceVerificationStatus
import com.ssafy.anvi.feature.identity.model.FaceVerificationUiState
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar

private const val FACE_GUIDE_ASPECT_RATIO = 0.72f
private val FaceGuideBaseTopOffset = (-30).dp
private val FaceGuideShiftDown = 88.dp

@Composable
fun FaceVerificationScreen(
    uiState: FaceVerificationUiState,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onFrame: (Bitmap, Int, Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val progressRatio = (
        uiState.acceptedFrames / uiState.targetFrames.coerceAtLeast(1).toFloat()
        ).coerceIn(0f, 1f)
    val animatedProgress by animateFloatAsState(
        targetValue = progressRatio,
        label = "faceVerificationProgress",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.surface),
    ) {
        val ovalWidth = maxWidth * 0.78f
        val ovalHeight = ovalWidth / FACE_GUIDE_ASPECT_RATIO
        val baseOvalTop = ((maxHeight - ovalHeight) / 2) + FaceGuideBaseTopOffset
        val ovalTop = baseOvalTop + FaceGuideShiftDown
        val guideMessage = faceGuideMessage(uiState)
        val isErrorGuide = isErrorGuideMessage(uiState)

        IdentityCameraPreview(
            modifier = Modifier.fillMaxSize(),
            lensFacing = CameraSelector.LENS_FACING_FRONT,
            onFrame = onFrame,
        )

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = 0.99f }
        ) {
            drawRect(color = Color.Black.copy(alpha = 0.62f))

            val ovalWidthPx = size.width * 0.78f
            val ovalHeightPx = ovalWidthPx / FACE_GUIDE_ASPECT_RATIO
            val left = (size.width - ovalWidthPx) / 2f
            val top = ovalTop.toPx()
            val ovalOffset = Offset(left, top)
            val ovalSize = Size(ovalWidthPx, ovalHeightPx)
            val strokeWidth = 5.dp.toPx()

            drawOval(
                color = Color.Transparent,
                topLeft = ovalOffset,
                size = ovalSize,
                blendMode = BlendMode.Clear,
            )

            drawOval(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = ovalOffset,
                size = ovalSize,
                style = Stroke(width = strokeWidth),
            )

            if (animatedProgress > 0f) {
                drawArc(
                    color = AppColors.identitySuccessHighlight,
                    startAngle = -90f,
                    sweepAngle = 360f * animatedProgress,
                    useCenter = false,
                    topLeft = ovalOffset,
                    size = ovalSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round),
                )
            }
        }

        IdentityFlowTopBar(
            onBackClick = onBackClick,
            onHomeClick = onHomeClick,
            rotateButtons = false,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp),
        )

        FaceProgressChip(
            acceptedFrames = uiState.acceptedFrames,
            targetFrames = uiState.targetFrames,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 82.dp, end = AppSpacing.lg),
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = baseOvalTop)
                .fillMaxWidth(0.78f)
                .background(
                    color = if (isErrorGuide) AppColors.errorContainer else Color.Black.copy(alpha = 0.72f),
                    shape = RoundedCornerShape(24.dp),
                )
                .padding(horizontal = 20.dp, vertical = 12.dp),
        ) {
            Text(
                text = guideMessage,
                color = if (isErrorGuide) AppColors.errorText else Color.White,
                textAlign = TextAlign.Center,
                style = AppTypographyTokens.bodyMedium,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FaceProgressChip(
    acceptedFrames: Int,
    targetFrames: Int,
    modifier: Modifier = Modifier,
) {
    val normalizedTarget = targetFrames.coerceAtLeast(1)
    val isComplete = acceptedFrames >= normalizedTarget
    Box(
        modifier = modifier
            .background(
                color = if (isComplete) {
                    AppColors.identitySuccessHighlight.copy(alpha = 0.9f)
                } else {
                    Color.Black.copy(alpha = 0.7f)
                },
                shape = RoundedCornerShape(18.dp),
            )
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "${acceptedFrames.coerceAtMost(normalizedTarget)}/$normalizedTarget",
            color = Color.White,
            style = AppTypographyTokens.bodySmall,
            fontWeight = FontWeight.Bold,
        )
    }
}

private fun faceGuideMessage(uiState: FaceVerificationUiState): String {
    return when {
        !uiState.isReferenceReady -> "신분증 촬영을 다시 해주세요."
        uiState.status == FaceVerificationStatus.MISMATCH -> "얼굴이 일치하지 않습니다"
        uiState.rejectReason != null -> uiState.rejectReason
        uiState.acceptedFrames <= 0 -> "원 안에 얼굴을 맞춰주세요"
        !uiState.blinkSatisfied && uiState.acceptedFrames >= uiState.targetFrames -> "눈을 깜빡여주세요"
        uiState.acceptedFrames < uiState.targetFrames -> "얼굴을 유지해주세요"
        else -> "본인 여부를 확인 중입니다"
    }
}

private fun isErrorGuideMessage(uiState: FaceVerificationUiState): Boolean {
    return !uiState.isReferenceReady || uiState.status == FaceVerificationStatus.MISMATCH
}
