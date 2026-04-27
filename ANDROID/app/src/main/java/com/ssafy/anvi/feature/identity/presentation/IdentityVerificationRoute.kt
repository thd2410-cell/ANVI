package com.ssafy.anvi.feature.identity.presentation

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.identity.model.GuideStatus
import com.ssafy.anvi.feature.identity.vm.IdentityVerificationViewModel
import kotlinx.coroutines.delay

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

    LaunchedEffect(uiState.isFacePhotoDetected, uiState.guideStatus) {
        if (uiState.isFacePhotoDetected && uiState.guideStatus == GuideStatus.READY) {
            delay(1500L) // 정상 가이드 상태를 1.5초 유지 시
            if (!uiState.isRefreshing && !uiState.isOcrConfirmed) {
                viewModel.processIdWithVlm(onDone = onCaptureDone)
            }
        }
    }

    IdentityVerificationScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onHomeClick = onHomeClick,
        onShutterClick = { 
            viewModel.processIdWithVlm(onDone = onCaptureDone)
        },
        onRetakeClick = viewModel::resetOcr,
        onCaptureDone = onCaptureDone,
        onFrame = { bitmap, rotation, timestamp ->
            viewModel.analyzeFrame(bitmap, rotation, timestamp)
        },
    )
}
