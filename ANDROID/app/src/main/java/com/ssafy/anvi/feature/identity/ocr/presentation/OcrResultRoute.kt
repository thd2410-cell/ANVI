package com.ssafy.anvi.feature.identity.ocr.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.identity.ocr.vm.OcrResultViewModel

@Composable
fun OcrResultRoute(
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onRetakeClick: () -> Unit = {},
    onNextClick: () -> Unit = {},
    onRefreshClick: () -> Unit = {},
    viewModel: OcrResultViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    OcrResultScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onHomeClick = onHomeClick,
        onRetakeClick = onRetakeClick,
        onNextClick = onNextClick,
        onRefreshClick = onRefreshClick,
    )
}
