package com.ssafy.anvi.feature.identity.ocr.presentation

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.feature.identity.ocr.model.OcrResultUiState
import com.ssafy.anvi.feature.identity.ocr.presentation.component.NextStepButton
import com.ssafy.anvi.feature.identity.ocr.presentation.component.OcrResultCard
import com.ssafy.anvi.feature.identity.ocr.presentation.component.RetakeButton
import com.ssafy.anvi.feature.identity.presentation.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.presentation.component.IdentityFlowTopBar
import com.ssafy.anvi.feature.identity.presentation.component.VerificationFrame

/** ID 카드 가로 비율 (IdentityVerificationScreen 과 동일 값 유지). */
private const val ID_CARD_ASPECT_RATIO_LANDSCAPE = 85.6f / 54f

/**
 * OCR 추출 결과 화면 (portrait 잠금).
 *
 * 카메라 프리뷰 위에 추출된 이름·주민등록번호 카드를 오버레이.
 * 하단 Row 에 [재촬영] / [다음 단계] 두 버튼 자연 배치.
 *
 * 이전엔 가로 모드 가정으로 모든 요소를 90° 회전(graphicsLayer)했으나
 * portrait 전환 후엔 회전 hack 없이 자연스러운 세로 흐름.
 */
@Composable
fun OcrResultScreen(
    uiState: OcrResultUiState,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onRetakeClick: () -> Unit,
    onNextClick: () -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LockPortrait()

    Box(modifier = modifier.fillMaxSize()) {
        IdentityCameraPreview(modifier = Modifier.fillMaxSize())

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

        OcrResultCard(
            name = uiState.name,
            residentIdMasked = uiState.residentIdMasked,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.78f),
        )

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = AppSpacing.section)
                .fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (uiState.latencyMs > 0) {
                Text(
                    text = "판독 소요 시간: ${uiState.latencyMs}ms",
                    color = Color.White.copy(alpha = 0.7f),
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.padding(bottom = AppSpacing.md),
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RetakeButton(onClick = onRetakeClick)
                Spacer(modifier = Modifier.width(AppSpacing.sm))
                NextStepButton(onClick = onNextClick)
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
