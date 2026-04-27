package com.ssafy.anvi.feature.identity.face.presentation

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.identity.face.model.FaceCaptureResult
import com.ssafy.anvi.feature.identity.face.vm.FaceVerificationViewModel

@Composable
fun FaceVerificationRoute(
    onBackClick: () -> Unit = {},
    onHomeClick: () -> Unit = {},
    onSuccess: (Boolean) -> Unit = { _ -> },
    referenceProfile: List<Float>? = null, // 신분증에서 추출된 프로필
    viewModel: FaceVerificationViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.reset()
        referenceProfile?.let { viewModel.setReferenceProfile(it) }
        
        // 자동 캡처 이벤트 관찰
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
