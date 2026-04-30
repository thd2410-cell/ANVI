package com.ssafy.anvi.feature.surroundings.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.surroundings.ui.component.RotationProgressOverlay
import com.ssafy.anvi.feature.surroundings.ui.component.SnapshotStrip
import com.ssafy.anvi.feature.surroundings.ui.component.EnvironmentPhoneDetectedCard
import com.ssafy.anvi.feature.surroundings.ui.component.EnvironmentSuccessCard
import com.ssafy.anvi.feature.surroundings.ui.component.EnvironmentWarningCard
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar

/**
 * 360° 환경 촬영 캡처 화면.
 *
 * **방향**: 가로(LANDSCAPE) 강제 잠금 + 시스템 바 immersive 숨김.
 *
 * **두 단계 표시**
 * - !isStarted: ReadyOverlay (안내 + START 버튼). orientation 변경 후 자세잡기 시간 확보.
 * - isStarted: RotationProgressOverlay + SnapshotStrip + 재시작 버튼
 *
 * onStart, onStop, onReset 콜백은 ViewModel 메서드와 1:1 매핑.
 */
@Composable
fun EnvironmentCaptureScreen(
    uiState: EnvironmentScanUiState,
    onHomeClick: () -> Unit,
    onCompletedHomeClick: () -> Unit,
    onFrame: (Bitmap, Int, Long) -> Unit,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onReset: () -> Unit,
) {
    LockLandscape()
    HideSystemBars()

    DisposableEffect(Unit) {
        onDispose { onStop() }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.surface),
    ) {
        IdentityCameraPreview(
            modifier = Modifier.fillMaxSize(),
            onFrame = onFrame,
        )

        IdentityFlowTopBar(
            onBackClick = null,
            onHomeClick = if (uiState.isComplete) onCompletedHomeClick else onHomeClick,
            rotateButtons = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = AppSpacing.lg, top = AppSpacing.lg),
        )

        if (uiState.isStarted) {
            RotationProgressOverlay(state = uiState)

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = AppSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                SnapshotStrip(snapshots = uiState.snapshots)

                Button(
                    modifier = Modifier.padding(top = AppSpacing.md),
                    onClick = {
                        if (uiState.isComplete) onCompletedHomeClick() else {
                            onReset()
                            onStart()
                        }
                    },
                    enabled = uiState.isComplete || uiState.degrees > 0,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.primary,
                        disabledContainerColor = AppColors.controlBorder,
                    ),
                ) {
                    Text(text = if (uiState.isComplete) "다음 단계" else "처음부터 다시")
                }
            }
        } else {
            ReadyOverlay(onStart = onStart)
        }
    }
}

@Composable
private fun ReadyOverlay(onStart: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000)),
    ) {
        Column(
            modifier = Modifier.align(Alignment.Center),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .background(Color(0xCC1D1F24), RoundedCornerShape(AppRadius.smMd))
                    .padding(horizontal = AppSpacing.xxxl, vertical = AppSpacing.lg),
            ) {
                Text(
                    text = "준비가 되면 시작 버튼을 눌러 주세요\n버튼을 누른 자리에서 한 방향으로 천천히 한 바퀴 돌아주세요",
                    color = AppColors.textInverse,
                    style = AppTypographyTokens.bodyMedium,
                    textAlign = TextAlign.Center,
                )
            }
            Button(
                onClick = onStart,
                modifier = Modifier.padding(top = AppSpacing.xxxl),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary),
            ) {
                Text(text = "시작하기", style = AppTypographyTokens.bodyStrong)
            }
        }
    }
}

/**
 * 화면 진입 동안 Activity orientation을 LANDSCAPE 로 잠그고 이탈 시 원복.
 *
 * AndroidManifest의 configChanges 선언과 함께 동작 — orientation 변경 시
 * Activity 가 재생성되지 않고 Compose가 자동 reflow.
 */
@Composable
private fun LockLandscape() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context.findActivity() ?: return@DisposableEffect onDispose { }
        val original = activity.requestedOrientation
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        onDispose {
            activity.requestedOrientation = original
        }
    }
}

/**
 * 화면 진입 동안 status bar + navigation bar 모두 immersive 모드로 숨김.
 *
 * BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE: 사용자가 화면 가장자리에서 스와이프하면
 * 일시적으로 다시 나타나는 표준 immersive sticky 동작.
 */
@Composable
private fun HideSystemBars() {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
            ?: return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, view)
        val previousBehavior = controller.systemBarsBehavior
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = previousBehavior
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
