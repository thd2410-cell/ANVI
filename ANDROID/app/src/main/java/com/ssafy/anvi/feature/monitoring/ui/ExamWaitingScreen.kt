package com.ssafy.anvi.feature.monitoring.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import kotlinx.coroutines.delay
import java.util.concurrent.TimeUnit

@Composable
fun ExamWaitingScreen(
    modifier: Modifier = Modifier,
    scheduledStartMillis: Long,
    onEnterExamClick: () -> Unit,
    onHomeClick: () -> Unit,
) {
    LockLandscape()
    HideSystemBars()

    var showLeaveDialog by remember { mutableStateOf(false) }
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasEnteredExam by remember { mutableStateOf(false) }

    // 대기 화면에서 이탈하면 사전점검을 다시 해야 하므로 뒤로가기와 홈 이동을 같은 확인 흐름으로 묶는다.
    BackHandler {
        showLeaveDialog = true
    }

    // 시험 시작 시각까지 남은 시간을 현재 기기 시간 기준으로 1초마다 갱신한다.
    LaunchedEffect(scheduledStartMillis) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val remainingMillis = (scheduledStartMillis - currentTimeMillis).coerceAtLeast(0L)

    // 남은 시간이 끝나면 자동으로 시험 화면으로 진입한다.
    LaunchedEffect(remainingMillis, hasEnteredExam) {
        if (!hasEnteredExam && remainingMillis <= 0L) {
            hasEnteredExam = true
            onEnterExamClick()
        }
    }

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
    // 실제 화면과 Preview가 같은 렌더링 로직을 공유하도록 남은 시간 문자열을 Content 내부에서 계산한다.
    val totalSeconds = TimeUnit.MILLISECONDS.toSeconds(remainingMillis.coerceAtLeast(0L))
    val hours = totalSeconds / 3_600
    val minutes = (totalSeconds % 3_600) / 60
    val seconds = totalSeconds % 60
    val countdownText = if (hours > 0) {
        "${hours}시간 ${minutes}분 ${seconds}초 남음"
    } else {
        "${minutes}분 ${seconds}초 남음"
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .padding(horizontal = AppSpacing.xlPlus, vertical = AppSpacing.xxxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.xl),
    ) {
        Text(
            text = "시험 입장 대기",
            color = AppColors.textPrimary,
            style = AppTypographyTokens.screenTitle.copy(fontWeight = FontWeight.ExtraBold),
        )

        Text(
            text = countdownText,
            color = AppColors.primary,
            style = AppTypographyTokens.screenTitle.copy(fontWeight = FontWeight.ExtraBold),
        )

        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            ExamWaitingBullet("모든 사전 점검이 완료되었습니다.")
            ExamWaitingBullet("감독관이 시험 시작을 하면 시험 감독 페이지로 넘어갑니다.")
            ExamWaitingBullet("시험 중 해당 페이지 이탈 시 재입장이 불가합니다.")
        }

        Button(onClick = onRequestHome) {
            Text("홈으로")
        }
    }

    // 홈으로 이동하면 시험 입장 세션이 초기화되므로 사용자에게 한 번 더 확인받는다.
    if (showLeaveDialog) {
        AlertDialog(
            onDismissRequest = onDismissLeaveDialog,
            title = {
                Text("홈으로 이동")
            },
            text = {
                Text("홈으로 이동 시 사전점검을 다시 하셔야 합니다.")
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
private fun ExamWaitingBullet(text: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = "•",
            color = AppColors.textPrimary,
            style = AppTypographyTokens.bodyStrong,
        )
        Text(
            text = text,
            color = AppColors.textPrimary,
            style = AppTypographyTokens.bodyStrong,
            textAlign = TextAlign.Start,
            modifier = Modifier.padding(start = AppSpacing.sm),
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
 * 화면 진입 동안 시스템 바(상태바·네비게이션바)를 숨겨 풀스크린으로 표시하고
 * 이탈 시 다시 노출. 시험 대기/진행 흐름에서 응시자 시야 정리 + 시스템 UI 통일.
 * swipe-from-edge 로 일시 노출은 가능 (BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE).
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
 * 화면 진입 동안 Activity orientation 을 LANDSCAPE 로 잠그고 이탈 시 원복.
 * 직전 화면(CameraSettingScreen)과 동일 패턴 — 시험 진행 흐름의 가로 일관성 유지.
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
