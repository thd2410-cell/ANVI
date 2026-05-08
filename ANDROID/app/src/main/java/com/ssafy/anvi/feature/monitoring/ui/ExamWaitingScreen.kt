package com.ssafy.anvi.feature.monitoring.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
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
    BackHandler(onBack = onHomeClick)
    var currentTimeMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var hasEnteredExam by remember { mutableStateOf(false) }

    LaunchedEffect(scheduledStartMillis) {
        while (true) {
            currentTimeMillis = System.currentTimeMillis()
            delay(1_000)
        }
    }

    val remainingMillis = (scheduledStartMillis - currentTimeMillis).coerceAtLeast(0L)
    val remainingMinutes = TimeUnit.MILLISECONDS.toMinutes(remainingMillis)
    val remainingSeconds = TimeUnit.MILLISECONDS.toSeconds(remainingMillis) % 60
    val countdownText = String.format("%02d:%02d", remainingMinutes, remainingSeconds)

    LaunchedEffect(remainingMillis, hasEnteredExam) {
        if (!hasEnteredExam && remainingMillis <= 0L) {
            hasEnteredExam = true
            onEnterExamClick()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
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

        Text(
            text = "카메라 세팅이 완료되었습니다. 다음 단계에서 남은 시간 표시와 시험장 입장 동작을 연결할 예정입니다.",
            color = AppColors.textPrimary,
            style = AppTypographyTokens.bodyStrong,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Button(
            onClick = {
                if (!hasEnteredExam) {
                    hasEnteredExam = true
                    onEnterExamClick()
                }
            }
        ) {
            Text("바로 시험장 입장")
        }

        Button(onClick = onHomeClick) {
            Text("홈으로")
        }
    }
}
