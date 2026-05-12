package com.ssafy.anvi.feature.identity.ui.ocr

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
import com.ssafy.anvi.feature.identity.model.OcrResultUiState
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar
import com.ssafy.anvi.feature.identity.ui.component.VerificationFrame
import com.ssafy.anvi.feature.identity.ui.ocr.component.NextStepButton
import com.ssafy.anvi.feature.identity.ui.ocr.component.OcrResultCard
import com.ssafy.anvi.feature.identity.ui.ocr.component.RetakeButton

private const val ID_CARD_ASPECT_RATIO_LANDSCAPE = 85.6f / 54f

@Composable
fun OcrResultScreen(
    uiState: OcrResultUiState,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onRetakeClick: () -> Unit,
    onNextClick: () -> Unit,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    errorMessage: String? = null,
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
            if (errorMessage != null) {
                Text(
                    text = errorMessage,
                    color = Color(0xFFFF6B6B),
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
                NextStepButton(
                    onClick = onNextClick,
                    enabled = !isLoading,
                    text = if (isLoading) "확인 중..." else "얼굴 인식 하기",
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
