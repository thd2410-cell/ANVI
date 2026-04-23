package com.ssafy.anvi.feature.identity.ocr.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.feature.identity.ocr.model.OcrResultUiState
import com.ssafy.anvi.feature.identity.ocr.presentation.OcrResultScreen

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun OcrResultScreenPreview() {
    ANVITheme {
        OcrResultScreen(
            uiState = OcrResultUiState(),
            onBackClick = {},
            onHomeClick = {},
            onRetakeClick = {},
            onNextClick = {},
            onRefreshClick = {},
        )
    }
}
