package com.ssafy.anvi.feature.environment.presentation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.environment.presentation.component.SnapshotWithBoxes

/**
 * 환경 촬영 분석 결과 화면.
 *
 * **레이아웃**
 * - 헤더: 상태별 제목·부제목 (분석 중 / 깨끗 / 위반 감지)
 * - 본문: 12장을 3열 LazyVerticalGrid로 표시. 각 셀에 bbox 오버레이.
 * - 푸터: [재촬영] + [다음 단계] 두 버튼
 *
 * **다음 단계 버튼 활성화 규칙**
 * - state.isClean (= 위반 0장) && !isAnalyzing → 활성
 * - 그 외 → 비활성 ("부정 물체 정리 후 재촬영" 안내)
 *
 * 위반이 1장이라도 있으면 사용자는 부정 물체를 치우고 재촬영해야만 다음 단계로 진행 가능.
 */
@Composable
fun EnvironmentResultScreen(
    state: EnvironmentResultUiState,
    onRetake: () -> Unit,
    onNext: () -> Unit,
    onHomeClick: () -> Unit,
) {
    LockPortrait()

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.surface),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            ResultHeader(
                state = state,
                onHomeClick = onHomeClick,
            )

            if (state.isAnalyzing && state.analyses.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(AppSpacing.xxxxl),
                    contentAlignment = Alignment.Center,
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator(color = AppColors.primary)
                        Text(
                            text = "촬영된 12장을 분석하고 있어요...",
                            modifier = Modifier.padding(top = AppSpacing.lg),
                            style = AppTypographyTokens.bodyMedium,
                            color = AppColors.textPrimary,
                        )
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(3),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(
                        start = AppSpacing.lg,
                        end = AppSpacing.lg,
                        top = AppSpacing.sm,
                        bottom = AppSpacing.sm,
                    ),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                    items(state.analyses, key = { it.snapshot.timestamp }) { analysis ->
                        SnapshotWithBoxes(
                            analysis = analysis,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(3f / 4f),
                        )
                    }
                }
            }

            ResultFooter(
                state = state,
                onRetake = onRetake,
                onNext = onNext,
            )
        }
    }
}

@Composable
private fun ResultHeader(
    state: EnvironmentResultUiState,
    onHomeClick: () -> Unit,
) {
    val violated = state.violatedSnapshots
    val total = state.totalSnapshots
    val isClean = state.isClean
    val title = when {
        state.isAnalyzing && state.analyses.isEmpty() -> "분석 중"
        isClean -> "주변 환경이 깨끗합니다"
        violated > 0 -> "부정 행위 의심 물체가 감지되었습니다"
        else -> "분석 결과"
    }
    val subtitle = when {
        state.isAnalyzing && state.analyses.isEmpty() -> "잠시만 기다려 주세요"
        total == 0 -> ""
        isClean -> "12장 모두 통과 — 다음 단계로 진행할 수 있어요"
        else -> "총 ${total}장 중 ${violated}장에서 의심 물체 감지"
    }
    val titleColor = when {
        state.isAnalyzing && state.analyses.isEmpty() -> AppColors.textPrimary
        isClean -> AppColors.successText
        violated > 0 -> AppColors.errorText
        else -> AppColors.textPrimary
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.background)
            .padding(
                start = AppSpacing.lg,
                end = AppSpacing.lg,
                top = AppSpacing.xxxxl,
                bottom = AppSpacing.lg,
            ),
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = title,
                    style = AppTypographyTokens.bodyStrong,
                    color = titleColor,
                )
                OutlinedButton(onClick = onHomeClick) {
                    Text("홈")
                }
            }
            if (subtitle.isNotEmpty()) {
                Text(
                    text = subtitle,
                    style = AppTypographyTokens.bodySmall,
                    color = AppColors.textSecondary,
                    modifier = Modifier.padding(top = AppSpacing.xs),
                )
            }
        }
    }
}

@Composable
private fun ResultFooter(
    state: EnvironmentResultUiState,
    onRetake: () -> Unit,
    onNext: () -> Unit,
) {
    val canProceed = state.isClean && !state.isAnalyzing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.background)
            .padding(AppSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OutlinedButton(
            onClick = onRetake,
            modifier = Modifier
                .weight(1f)
                .size(width = 0.dp, height = 56.dp),
            enabled = !state.isAnalyzing,
        ) {
            Text("재촬영", style = AppTypographyTokens.bodyMedium)
        }
        Button(
            onClick = onNext,
            modifier = Modifier
                .weight(1f)
                .size(width = 0.dp, height = 56.dp),
            enabled = canProceed,
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.primary,
                disabledContainerColor = AppColors.controlBorder,
            ),
        ) {
            Text(
                text = if (canProceed) "다음 단계" else "부정 물체 정리 후 재촬영",
                style = AppTypographyTokens.bodyMedium,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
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
