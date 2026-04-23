package com.ssafy.anvi.feature.identity.face.presentation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.identity.face.model.FaceCaptureResult
import com.ssafy.anvi.feature.identity.face.vm.FaceVerificationViewModel

@Composable
fun FaceVerificationRoute(
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onSuccess: (String, String) -> Unit = { _, _ -> },
    viewModel: FaceVerificationViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    FaceVerificationScreen(
        uiState = uiState,
        onBackClick = onBackClick,
        onHomeClick = onHomeClick,
        onCaptureClick = {
            when (viewModel.onCaptureClick()) {
                FaceCaptureResult.MISMATCH -> Unit
                FaceCaptureResult.MATCHED -> {
                    onSuccess(uiState.name, uiState.birthDate)
                    viewModel.reset()
                }
            }
        },
    )
}
