package com.ssafy.anvi.feature.identity.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.camera.core.CameraSelector
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.feature.identity.ui.component.CameraSwitchButton
import com.ssafy.anvi.feature.identity.model.GuideStatus
import com.ssafy.anvi.feature.identity.model.IdentityUiState
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar
import com.ssafy.anvi.feature.identity.ui.component.VerificationFrame

/**
 * ID 카드 가로:세로 = 85.6mm : 54mm = 1.585.
 * portrait 활동에서 VerificationFrame 의 aspectRatio로 사용.
 */
private const val ID_CARD_ASPECT_RATIO_LANDSCAPE = 85.6f / 54f

/**
 * 신분증 촬영 화면 (portrait 잠금).
 *
 * 사용자가 핸드폰을 세로로 들고 ID 카드를 가로 방향으로 프레임 안에 맞춘다.
 * VerificationFrame은 portrait 화면에서 가로로 긴 직사각형 모양으로 표시된다.
 */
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
    LockPortrait()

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
            rotateButtons = false,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp),
        )

        VerificationFrame(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.92f)
                .aspectRatio(ID_CARD_ASPECT_RATIO_LANDSCAPE),
        )

        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 96.dp, start = 24.dp, end = 24.dp)
                .background(Color(0xCC1D1F24), RoundedCornerShape(10.dp))
                .fillMaxWidth(0.92f)
                .padding(horizontal = 16.dp, vertical = 10.dp),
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
                .size(72.dp)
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
                    modifier = Modifier.size(28.dp),
                    color = AppColors.surface,
                    strokeWidth = 2.dp
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .background(AppColors.surface, CircleShape),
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

@Composable
private fun LockPortrait() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context.findActivity() ?: return@DisposableEffect onDispose { }
        val original = activity.requestedOrientation
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        onDispose {
            activity.requestedOrientation = original
        }
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
