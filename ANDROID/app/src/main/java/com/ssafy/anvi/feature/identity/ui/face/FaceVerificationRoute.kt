package com.ssafy.anvi.feature.identity.ui.face

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.identity.model.FaceCaptureResult
import com.ssafy.anvi.feature.identity.viewmodel.FaceVerificationViewModel

@Composable
fun FaceVerificationRoute(
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onSuccess: (Boolean) -> Unit = { _ -> },
    viewModel: FaceVerificationViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.reset()

        viewModel.verificationEvents.collect { result: FaceCaptureResult ->
            if (result == FaceCaptureResult.MATCHED) {
                onSuccess(true)
                viewModel.reset()
            }
        }
    }

    FaceVerificationScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onHomeClick = onHomeClick,
        onFrame = { bitmap, rotation, timestamp ->
            viewModel.analyzeFrame(bitmap, rotation, timestamp)
        },
        onCaptureClick = {
            val isMatched = viewModel.onCaptureClick() == FaceCaptureResult.MATCHED
            onSuccess(isMatched)
            viewModel.reset()
        },
    )
}
