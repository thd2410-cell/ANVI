package com.ssafy.anvi.feature.identity.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.identity.vm.IdentityVerificationViewModel

@Composable
fun IdentityVerificationRoute(
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onCaptureDone: () -> Unit = {},
    resetSignal: Int = 0,
    viewModel: IdentityVerificationViewModel = viewModel(),
) {
    LaunchedEffect(resetSignal) {
        if (resetSignal > 0) {
            viewModel.resetOcr()
        }
    }

    val uiState by viewModel.uiState.collectAsState()
    IdentityVerificationScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onHomeClick = onHomeClick,
        onRefresh = viewModel::refreshGuide,
        onShutterClick = viewModel::mockConfirmOcr,
        onRetakeClick = viewModel::resetOcr,
        onCaptureDone = onCaptureDone,
        onSetGuideStatus = viewModel::setGuideStatus,
    )
}
