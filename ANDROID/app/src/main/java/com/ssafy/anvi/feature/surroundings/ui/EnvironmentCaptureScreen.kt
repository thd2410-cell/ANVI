package com.ssafy.anvi.feature.surroundings.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.surroundings.sensor.RotationTracker.Companion.MAX_SNAPSHOTS
import com.ssafy.anvi.feature.surroundings.ui.component.RotationProgressOverlay
import com.ssafy.anvi.feature.surroundings.ui.component.SnapshotStrip

private val GuidePillBg = Color(0xCC1D1F24)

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

        if (uiState.isStarted) {
            ProgressTopBar(
                isComplete = uiState.isComplete,
                onActionClick = {
                    if (uiState.isComplete) {
                        onCompletedHomeClick()
                    } else {
                        onReset()
                        onStart()
                    }
                },
                onHomeClick = onHomeClick,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.lg),
            )

            RotationProgressOverlay(
                state = uiState,
                modifier = Modifier.fillMaxSize(),
            )

            GuidePill(
                text = resolveGuideMessage(uiState),
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 188.dp),
            )

            CaptureCountPill(
                capturedSnapshots = uiState.capturedSnapshots,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(bottom = 232.dp),
            )

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.lg),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                SnapshotStrip(
                    snapshots = uiState.snapshots,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            ReadyOverlay(onStart = onStart)
        }
    }
}

@Composable
private fun ReadyOverlay(onStart: () -> Unit) {
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000)),
    ) {
        val contentWidth = (maxWidth * 0.62f).coerceIn(280.dp, 420.dp)
        val videoHeight = (contentWidth * 0.5625f).coerceIn(180.dp, 270.dp)

        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .width(contentWidth),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCC1D1F24), RoundedCornerShape(AppRadius.lg))
                    .padding(
                        horizontal = AppSpacing.smMd,
                        vertical = AppSpacing.sm,
                    ),
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    EnvironmentGuideVideo(
                        contentWidth = contentWidth - (AppSpacing.lg * 2),
                        videoHeight = videoHeight,
                    )

                    Box(
                        modifier = Modifier
                            .padding(top = AppSpacing.sm)
                            .widthIn(min = 220.dp)
                            .background(Color(0x331D1F24), RoundedCornerShape(AppRadius.smMd))
                            .padding(horizontal = AppSpacing.sm, vertical = AppSpacing.sm),
                    ) {
                        Text(
                            text = "주변 환경을 360도 회전하며 촬영해주세요.",
                            color = AppColors.textInverse,
                            style = AppTypographyTokens.bodyMedium,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }

            Button(
                onClick = onStart,
                modifier = Modifier
                    .padding(top = AppSpacing.md)
                    .defaultMinSize(minWidth = 72.dp, minHeight = 36.dp),
                contentPadding = PaddingValues(
                    horizontal = AppSpacing.smMd,
                    vertical = AppSpacing.xs,
                ),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary),
            ) {
                Text(
                    text = "시작하기",
                    style = AppTypographyTokens.bodyStrong,
                )
            }

        }
    }
}

@Composable
private fun ProgressTopBar(
    isComplete: Boolean,
    onActionClick: () -> Unit,
    onHomeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.Top,
    ) {
        Button(
            onClick = onActionClick,
            shape = RoundedCornerShape(AppRadius.pill),
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.textInverse,
                contentColor = AppColors.textPrimary,
            ),
            contentPadding = PaddingValues(
                horizontal = AppSpacing.lg,
                vertical = AppSpacing.smPlus,
            ),
        ) {
            Text(
                text = if (isComplete) "다음 단계" else "다시하기",
                style = AppTypographyTokens.bodySmall,
            )
        }

        Box(
            modifier = Modifier
                .size(AppSpacing.giant)
                .background(AppColors.surface, CircleShape)
                .border(AppStroke.thin, AppColors.cardBorder, CircleShape)
                .clickable(onClick = onHomeClick),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(R.drawable.home_24),
                contentDescription = "홈",
                modifier = Modifier.size(AppSpacing.xlPlus),
            )
        }
    }
}

@Composable
private fun GuidePill(
    text: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .background(GuidePillBg, RoundedCornerShape(AppRadius.pill))
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.smPlus),
    ) {
        Text(
            text = text,
            color = AppColors.textInverse,
            style = AppTypographyTokens.bodySmall,
            textAlign = TextAlign.Center,
        )
    }
}

@Composable
private fun CaptureCountPill(
    capturedSnapshots: Int,
    modifier: Modifier = Modifier,
) {
    Text(
        text = "$capturedSnapshots/$MAX_SNAPSHOTS",
        modifier = modifier,
        color = AppColors.textInverse,
        style = AppTypographyTokens.bodySmall,
        textAlign = TextAlign.Center,
    )
}

private fun resolveGuideMessage(state: EnvironmentScanUiState): String = when {
    state.isComplete -> "촬영이 완료되었습니다. 분석 페이지로 이동합니다."
    !state.sensorAvailable -> "이 기기는 회전 센서를 지원하지 않습니다."
    state.tooQuickWarning -> "너무 빠릅니다. 직접 몸을 천천히 돌려주세요."
    state.tooFast -> "조금 더 천천히 돌려주세요."
    state.reverseWarning -> "처음 방향으로 다시 돌려주세요."
    state.unstable -> "기기를 수평으로 유지해주세요."
    state.justReset -> "방향이 바뀌어 다시 시작합니다."
    else -> "오른쪽으로 카메라를 돌려주세요."
}

@Composable
private fun EnvironmentGuideVideo(
    contentWidth: Dp,
    videoHeight: Dp,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val videoUri = remember(context) {
        Uri.parse("android.resource://${context.packageName}/${R.raw.environment_guide}")
    }
    val exoPlayer = remember(context, videoUri) {
        ExoPlayer.Builder(context).build().apply {
            setMediaItem(MediaItem.fromUri(videoUri))
            repeatMode = Player.REPEAT_MODE_OFF
            playWhenReady = true
            prepare()
            addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(playbackState: Int) {
                    if (playbackState == Player.STATE_ENDED) {
                        playWhenReady = false
                    }
                }
            })
        }
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    AndroidView(
        factory = { ctx ->
            PlayerView(ctx).apply {
                useController = false
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
                setKeepContentOnPlayerReset(true)
                player = exoPlayer
            }
        },
        modifier = modifier
            .width(contentWidth)
            .height(videoHeight)
            .clip(RoundedCornerShape(AppRadius.smMd)),
        update = { view ->
            view.player = exoPlayer
        },
    )
}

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
