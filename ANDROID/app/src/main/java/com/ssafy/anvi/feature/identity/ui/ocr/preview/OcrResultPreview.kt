package com.ssafy.anvi.feature.identity.ui.ocr.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.feature.identity.model.OcrResultUiState
import com.ssafy.anvi.feature.identity.ui.ocr.OcrResultScreen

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
