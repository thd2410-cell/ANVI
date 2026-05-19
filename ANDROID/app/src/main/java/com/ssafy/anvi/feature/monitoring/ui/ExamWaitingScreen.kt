package com.ssafy.anvi.feature.monitoring.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.R
import com.ssafy.anvi.core.ai.ModelPreloader
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.feature.monitoring.vlm_test.VlmViewModel
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

@Composable
fun ExamWaitingScreen(
    modifier: Modifier = Modifier,
    scheduledStartMillis: Long,
    onHomeClick: () -> Unit,
) {
    LockLandscape()
    HideSystemBars()

    var showLeaveDialog by remember { mutableStateOf(false) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    BackHandler {
        showLeaveDialog = true
    }

    LaunchedEffect(scheduledStartMillis) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }

    // 사전 점검을 모두 통과해 대기 화면에 진입한 시점에 VLM 초기화를 미리 시작한다.
    // 모델 로딩이 10~30초 걸리므로 대기 시간 동안 미리 워밍업하면 시험 시작 직후 첫
    // detection 이 와도 즉시 추론 가능. VlmViewModel 은 Activity scope 라서 ExamMain 의
    // 동일 인스턴스와 공유되고, VlmInferenceEngine.initialize() 의 engine!=null 가드로
    // ExamMain 에서 다시 호출돼도 no-op 처리됨.
    val vlmViewModel: VlmViewModel = viewModel()
    val modelState by ModelPreloader.state.collectAsState()
    LaunchedEffect(modelState) {
        if (modelState == ModelPreloader.State.READY) {
            vlmViewModel.initializeVlm()
        }
    }

    val remainingMillis = (scheduledStartMillis - currentTimeMillis).coerceAtLeast(0L)

    ExamWaitingContent(
        modifier = modifier,
        remainingMillis = remainingMillis,
        showLeaveDialog = showLeaveDialog,
        onRequestHome = { showLeaveDialog = true },
        onDismissLeaveDialog = { showLeaveDialog = false },
        onConfirmLeave = {
            showLeaveDialog = false
            onHomeClick()
        },
    )
}

@Composable
private fun ExamWaitingContent(
    modifier: Modifier = Modifier,
    remainingMillis: Long,
    showLeaveDialog: Boolean,
    onRequestHome: () -> Unit,
    onDismissLeaveDialog: () -> Unit,
    onConfirmLeave: () -> Unit,
) {
    val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(remainingMillis.coerceAtLeast(0L))
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    val countdownText = when {
        remainingMillis > 0 && hours > 0 -> "${hours}시간 ${minutes}분 ${seconds}초 남음"
        remainingMillis > 0 -> "${minutes}분 ${seconds}초 남음"
        else -> "조금만 기다려 주세요. 곧 시험이 시작됩니다."
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = AppSpacing.xlPlus, vertical = AppSpacing.xxxl),
    ) {
        WaitingHomeButton(
            onClick = onRequestHome,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding(),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = AppSpacing.xxxl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 720.dp),
            ) {
                Text(
                    text = "시험 입장 대기",
                    color = AppColors.textPrimary,
                    style = AppTypographyTokens.screenTitle.copy(
                        fontSize = 40.sp,
                        fontWeight = FontWeight.Black,
                    ),
                    textAlign = TextAlign.Center,
                )

                Text(
                    text = countdownText,
                    color = AppColors.primary,
                    style = AppTypographyTokens.screenTitle.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontFamily = FontFamily.Monospace,
                    ),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .padding(top = AppSpacing.md)
                        .fillMaxWidth(),
                )

                WaitingGuideCard(
                    modifier = Modifier.padding(top = AppSpacing.xxxl),
                )
            }
        }
    }

    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = onDismissLeaveDialog,
            title = {
                Text("홈으로 이동")
            },
            text = {
                Text("홈으로 이동하면 사전 점검을 다시 진행해야 합니다.")
            },
            confirmButton = {
                TextButton(onClick = onConfirmLeave) {
                    Text("확인")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissLeaveDialog) {
                    Text("취소")
                }
            },
        )
    }
}

@Composable
private fun WaitingHomeButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(AppSpacing.giant)
            .background(AppColors.surface, CircleShape)
            .border(AppStroke.thin, AppColors.cardBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Image(
            painter = painterResource(R.drawable.home_24),
            contentDescription = "홈",
            modifier = Modifier.size(AppSpacing.xlPlus),
        )
    }
}

@Composable
private fun WaitingGuideCard(
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 720.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFFF8F9FA)),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            ExamWaitingBullet(
                iconRes = R.drawable.ic_waiting_check,
                text = "모든 사전 점검이 완료되었습니다.",
            )
            ExamWaitingBullet(
                iconRes = R.drawable.ic_waiting_check,
                text = "감독관이 시험을 시작하면 시험 화면으로 자동 전환됩니다.",
            )
            ExamWaitingBullet(
                iconRes = R.drawable.ic_waiting_check,
                text = "시험 중에는 현재 화면을 이탈하거나 재입장할 수 없습니다.",
            )
        }
    }
}

@Composable
private fun ExamWaitingBullet(
    iconRes: Int,
    text: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            modifier = Modifier.padding(end = AppSpacing.md),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(iconRes),
                contentDescription = null,
                modifier = Modifier.size(45.dp),
                contentScale = ContentScale.Fit,
            )
        }
        Text(
            text = text,
            color = AppColors.textPrimary,
            style = AppTypographyTokens.bodyStrong,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 520.dp),
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    widthDp = 915,
    heightDp = 412,
    name = "Exam Waiting (Landscape)",
)
@Composable
private fun ExamWaitingScreenPreview() {
    ANVITheme(dynamicColor = false) {
        ExamWaitingContent(
            remainingMillis = TimeUnit.MINUTES.toMillis(5),
            showLeaveDialog = false,
            onRequestHome = {},
            onDismissLeaveDialog = {},
            onConfirmLeave = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    widthDp = 915,
    heightDp = 412,
    name = "Exam Waiting Start Soon (Landscape)",
)
@Composable
private fun ExamWaitingStartSoonPreview() {
    ANVITheme(dynamicColor = false) {
        ExamWaitingContent(
            remainingMillis = 0L,
            showLeaveDialog = false,
            onRequestHome = {},
            onDismissLeaveDialog = {},
            onConfirmLeave = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    widthDp = 915,
    heightDp = 412,
    name = "Exam Waiting Leave Dialog (Landscape)",
)
@Composable
private fun ExamWaitingLeaveDialogPreview() {
    ANVITheme(dynamicColor = false) {
        ExamWaitingContent(
            remainingMillis = TimeUnit.MINUTES.toMillis(5),
            showLeaveDialog = true,
            onRequestHome = {},
            onDismissLeaveDialog = {},
            onConfirmLeave = {},
        )
    }
}

/**
 * 화면 진입 동안 시스템 바를 숨기고 이탈 시 다시 복원한다.
 */
@Composable
private fun HideSystemBars() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context.findActivity() ?: return@DisposableEffect onDispose { }
        val window = activity.window
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
    }
}

/**
 * 화면 진입 동안 Activity 방향을 LANDSCAPE로 고정하고, 이탈 시 원복한다.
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

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
