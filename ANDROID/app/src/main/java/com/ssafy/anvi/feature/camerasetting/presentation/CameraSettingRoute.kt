package com.ssafy.anvi.feature.camerasetting.presentation

import androidx.compose.runtime.Composable

@Composable
fun CameraSettingRoute(
    onHomeClick: () -> Unit,
    onCompletedHomeClick: () -> Unit,
) {
    CameraSettingScreen(
        onHomeClick = onHomeClick,
        onCompletedHomeClick = onCompletedHomeClick,
    )
}
