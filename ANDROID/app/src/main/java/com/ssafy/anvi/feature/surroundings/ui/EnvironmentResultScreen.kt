package com.ssafy.anvi.feature.surroundings.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import android.graphics.BitmapFactory
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.surroundings.model.EnvironmentPrecheckUiState
import com.ssafy.anvi.feature.surroundings.ui.component.SnapshotWithBoxes

@Composable
fun EnvironmentResultScreen(
    state: EnvironmentResultUiState,
    onRetake: () -> Unit,
    onNext: () -> Unit,
    onHomeClick: () -> Unit,
    precheckUiState: EnvironmentPrecheckUiState = EnvironmentPrecheckUiState(),
    onPrecheckErrorDismiss: () -> Unit = {},
) {
    LockPortrait()

    // 그리드에서 클릭한 스냅샷 상세보기. null 이면 다이얼로그 닫힘.
    var selectedAnalysis by remember { mutableStateOf<SnapshotAnalysis?>(null) }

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
                                .aspectRatio(3f / 4f)
                                .clickable { selectedAnalysis = analysis },
                        )
                    }
                }
            }

            if (precheckUiState.errorMessage != null) {
                PrecheckErrorBanner(
                    message = precheckUiState.errorMessage,
                    onDismiss = onPrecheckErrorDismiss,
                )
            }

            ResultFooter(
                state = state,
                precheckUiState = precheckUiState,
                onRetake = onRetake,
                onNext = onNext,
            )
        }

        // 사진 1장 풀스크린 상세보기 — 그리드에서 셀 클릭 시 표시. bbox 그대로 보임.
        selectedAnalysis?.let { analysis ->
            SnapshotDetailDialog(
                analysis = analysis,
                onDismiss = { selectedAnalysis = null },
            )
        }
    }
}

@Composable
private fun SnapshotDetailDialog(
    analysis: SnapshotAnalysis,
    onDismiss: () -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.92f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            // SnapshotWithBoxes 그대로 재사용 — bbox 까지 함께 표시. ContentScale 은 컴포넌트 안에서 Crop 이지만
            // 풀스크린 크기에 맞춰 보임. 이미지 비율 그대로 보고 싶으면 별도 fit 이미지 사용.
            SnapshotWithBoxes(
                analysis = analysis,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(3f / 4f)
                    .padding(AppSpacing.xl),
            )

            // 좌상단 닫기 (X) 버튼
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(AppSpacing.lg)
                    .size(AppSpacing.giant)
                    .background(Color.White.copy(alpha = 0.2f), androidx.compose.foundation.shape.CircleShape)
                    .clickable(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "✕",
                    color = Color.White,
                    fontSize = 22.sp,
                )
            }
        }
    }
}

@Composable
private fun PrecheckErrorBanner(
    message: String,
    onDismiss: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.errorContainer)
            .clickable(onClick = onDismiss)
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
    ) {
        Text(
            text = message,
            style = AppTypographyTokens.bodySmall,
            color = AppColors.errorText,
        )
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
        isClean -> "시험 환경에 적합합니다."
        violated > 0 -> "부정행위 의심 물체가 감지되었습니다."
        else -> "분석 결과"
    }
    val subtitle = when {
        state.isAnalyzing && state.analyses.isEmpty() -> "잠시만 기다려 주세요."
        total == 0 -> ""
        isClean -> "12장 모두 통과 - 다음 단계로 진행할 수 있어요"
        else -> "총 ${total}장 중 ${violated}장에 의심 물체 감지"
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
                ResultHomeActionButton(onClick = onHomeClick)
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
private fun ResultHomeActionButton(
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(AppSpacing.giant)
            .background(AppColors.surface, androidx.compose.foundation.shape.CircleShape)
            .border(
                AppStroke.thin,
                AppColors.cardBorder,
                androidx.compose.foundation.shape.CircleShape,
            )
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
private fun ResultFooter(
    state: EnvironmentResultUiState,
    precheckUiState: EnvironmentPrecheckUiState,
    onRetake: () -> Unit,
    onNext: () -> Unit,
) {
    val canProceed = state.isClean && !state.isAnalyzing && !precheckUiState.isSaving
    val hasViolation = state.violatedSnapshots > 0
    val nextLabel = if (precheckUiState.isSaving) "저장 중..." else "다음 단계"

    if (hasViolation) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppColors.background)
                .padding(AppSpacing.lg),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onRetake,
                modifier = Modifier
                    .fillMaxWidth()
                    .size(width = 0.dp, height = 56.dp),
                enabled = !state.isAnalyzing,
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.errorText,
                    disabledContainerColor = AppColors.errorText.copy(alpha = 0.45f),
                ),
            ) {
                Text(
                    text = "재촬영",
                    style = AppTypographyTokens.bodyMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
            }
        }
    } else {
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
                enabled = !state.isAnalyzing && !precheckUiState.isSaving,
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
                    text = nextLabel,
                    style = AppTypographyTokens.bodyMedium,
                    color = Color.White,
                    textAlign = TextAlign.Center,
                )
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
