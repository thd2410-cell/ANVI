package com.ssafy.anvi.feature.identity.ocr.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.identity.ocr.vm.OcrResultViewModel

import com.ssafy.anvi.feature.identity.ocr.model.OcrResultUiState

@Composable
fun OcrResultRoute(
    ocrName: String,
    ocrBirth: String,
    latencyMs: Long = 0,
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onRetakeClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onRefreshClick: () -> Unit = {},
) {
    OcrResultScreen(
        uiState = OcrResultUiState(
            name = ocrName,
            residentIdMasked = ocrBirth,
            isCaptured = true,
            latencyMs = latencyMs
        ),
        onBackClick = onBackClick,
        onHomeClick = onHomeClick,
        onRetakeClick = onRetakeClick,
        onNextClick = onNextClick,
        onRefreshClick = onRefreshClick,
    )
}

