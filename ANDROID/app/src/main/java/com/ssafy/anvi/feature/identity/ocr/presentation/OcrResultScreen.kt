package com.ssafy.anvi.feature.identity.ocr.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.feature.identity.ocr.model.OcrResultUiState
import com.ssafy.anvi.feature.identity.ocr.presentation.component.NextStepButton
import com.ssafy.anvi.feature.identity.ocr.presentation.component.OcrResultCard
import com.ssafy.anvi.feature.identity.ocr.presentation.component.RetakeButton
import com.ssafy.anvi.feature.identity.presentation.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.presentation.component.IdentityFlowTopBar
import com.ssafy.anvi.feature.identity.presentation.component.VerificationFrame
import kotlin.math.roundToInt

private object OcrResultLayout {
    val cardOffsetX = 46.dp
    val cardOffsetY = (-4).dp
    val equalGap = 5.dp
}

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
    val density = LocalDensity.current
    val cardCenterXPx = with(density) { OcrResultLayout.cardOffsetX.toPx() }
    val cardCenterYPx = with(density) { OcrResultLayout.cardOffsetY.toPx() }
    val gapPx = with(density) { OcrResultLayout.equalGap.toPx() }

    var cardWidthPx by remember { mutableFloatStateOf(0f) }
    var cardHeightPx by remember { mutableFloatStateOf(0f) }
    var retakeWidthPx by remember { mutableFloatStateOf(0f) }
    var retakeHeightPx by remember { mutableFloatStateOf(0f) }
    var nextWidthPx by remember { mutableFloatStateOf(0f) }
    var nextHeightPx by remember { mutableFloatStateOf(0f) }

    val cardSpanXPx = if (cardHeightPx > 0f) cardHeightPx else cardWidthPx
    val retakeSpanXPx = if (retakeHeightPx > 0f) retakeHeightPx else retakeWidthPx
    val nextSpanXPx = if (nextHeightPx > 0f) nextHeightPx else nextWidthPx

    val retakeCenterXPx = if (cardSpanXPx > 0f && retakeSpanXPx > 0f) {
        cardCenterXPx - (cardSpanXPx / 2f + gapPx + retakeSpanXPx / 2f)
    } else {
        cardCenterXPx - with(density) { 90.dp.toPx() }
    }

    val nextCenterXPx = if (retakeSpanXPx > 0f && nextSpanXPx > 0f) {
        retakeCenterXPx - (retakeSpanXPx / 2f + gapPx + nextSpanXPx / 2f)
    } else {
        retakeCenterXPx - with(density) { 90.dp.toPx() }
    }

    Box(modifier = modifier.fillMaxSize()) {
        IdentityCameraPreview(modifier = Modifier.fillMaxSize())

        IdentityFlowTopBar(
            onBackClick = onBackClick,
            onHomeClick = onHomeClick,
            rotateButtons = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp),
        )

        VerificationFrame(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.78f),
        )

        OcrResultCard(
            name = uiState.name,
            residentIdMasked = uiState.residentIdMasked,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.52f)
                .offset { IntOffset(cardCenterXPx.roundToInt(), cardCenterYPx.roundToInt()) }
                .graphicsLayer { rotationZ = 90f }
                .onGloballyPositioned { coordinates ->
                    cardWidthPx = coordinates.size.width.toFloat()
                    cardHeightPx = coordinates.size.height.toFloat()
                },
        )

        RetakeButton(
            onClick = onRetakeClick,
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(retakeCenterXPx.roundToInt(), cardCenterYPx.roundToInt()) }
                .graphicsLayer { rotationZ = 90f }
                .onGloballyPositioned { coordinates ->
                    retakeWidthPx = coordinates.size.width.toFloat()
                    retakeHeightPx = coordinates.size.height.toFloat()
                },
        )

        NextStepButton(
            onClick = onNextClick,
            modifier = Modifier
                .align(Alignment.Center)
                .offset { IntOffset(nextCenterXPx.roundToInt(), cardCenterYPx.roundToInt()) }
                .graphicsLayer { rotationZ = 90f }
                .onGloballyPositioned { coordinates ->
                    nextWidthPx = coordinates.size.width.toFloat()
                    nextHeightPx = coordinates.size.height.toFloat()
                },
        )
    }
}
