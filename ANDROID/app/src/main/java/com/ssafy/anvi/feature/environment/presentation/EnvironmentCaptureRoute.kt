package com.ssafy.anvi.feature.environment.presentation

import androidx.compose.runtime.Composable

@Composable
fun EnvironmentCaptureRoute(
    onHomeClick: () -> Unit = {},
) {
    EnvironmentCaptureScreen(
        onHomeClick = onHomeClick,
    )
}
