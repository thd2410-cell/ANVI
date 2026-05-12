package com.ssafy.anvi.feature.identity.ui.ocr

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.identity.viewmodel.OcrResultViewModel

import com.ssafy.anvi.feature.identity.model.OcrResultUiState

@Composable
fun OcrResultRoute(
    ocrName: String,
    ocrBirth: String,
    latencyMs: Long = 0,
    isLoading: Boolean = false,
    errorMessage: String? = null,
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
        isLoading = isLoading,
        errorMessage = errorMessage,
        onBackClick = onBackClick,
        onHomeClick = onHomeClick,
        onRetakeClick = onRetakeClick,
        onNextClick = onNextClick,
        onRefreshClick = onRefreshClick,
    )
}

