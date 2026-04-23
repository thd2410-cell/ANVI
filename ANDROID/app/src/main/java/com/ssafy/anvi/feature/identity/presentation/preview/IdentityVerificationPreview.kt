package com.ssafy.anvi.feature.identity.presentation.preview

import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.feature.identity.model.IdentityUiState
import com.ssafy.anvi.feature.identity.presentation.IdentityVerificationScreen

@Preview(showBackground = true, widthDp = 360, heightDp = 800)
@Composable
private fun IdentityVerificationScreenPreview() {
    ANVITheme {
        IdentityVerificationScreen(
            uiState = IdentityUiState(),
            onBackClick = {},
            onHomeClick = {},
            onRefresh = {},
            onShutterClick = {},
            onRetakeClick = {},
            onCaptureDone = {},
            onSetGuideStatus = {},
        )
    }
}
