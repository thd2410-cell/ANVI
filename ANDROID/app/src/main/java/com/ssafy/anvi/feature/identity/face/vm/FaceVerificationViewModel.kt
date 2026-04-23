package com.ssafy.anvi.feature.identity.face.vm

import androidx.lifecycle.ViewModel
import com.ssafy.anvi.feature.identity.face.model.FaceCaptureResult
import com.ssafy.anvi.feature.identity.face.model.FaceVerificationStatus
import com.ssafy.anvi.feature.identity.face.model.FaceVerificationUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class FaceVerificationViewModel : ViewModel() {
    private val _uiState = MutableStateFlow(FaceVerificationUiState())
    val uiState: StateFlow<FaceVerificationUiState> = _uiState.asStateFlow()

    private var captureCount = 0

    fun onCaptureClick(): FaceCaptureResult {
        captureCount += 1

        return if (captureCount >= 2) {
            FaceCaptureResult.MATCHED
        } else {
            _uiState.value = _uiState.value.copy(status = FaceVerificationStatus.MISMATCH)
            FaceCaptureResult.MISMATCH
        }
    }

    fun reset() {
        captureCount = 0
        _uiState.value = _uiState.value.copy(status = FaceVerificationStatus.READY)
    }
}
