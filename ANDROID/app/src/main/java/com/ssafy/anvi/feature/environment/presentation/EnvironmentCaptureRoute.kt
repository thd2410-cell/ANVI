package com.ssafy.anvi.feature.environment.presentation

import androidx.compose.runtime.Composable

@Composable
fun EnvironmentCaptureRoute(
    onHomeClick: () -> Unit = {},
    onCompletedHomeClick: () -> Unit = {},
) {
    EnvironmentCaptureScreen(
        onHomeClick = onHomeClick,
        onCompletedHomeClick = onCompletedHomeClick,
    )
}
