package com.ssafy.anvi.feature.identity.face.vm

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import com.ssafy.anvi.core.ai.rotateToUpright
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.ai.FaceAnalysisEngine
import com.ssafy.anvi.core.ai.FaceIdentityAnalyzer
import com.ssafy.anvi.feature.identity.face.model.FaceCaptureResult
import com.ssafy.anvi.feature.identity.face.model.FaceVerificationStatus
import com.ssafy.anvi.feature.identity.face.model.FaceVerificationUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class FaceVerificationViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(FaceVerificationUiState())
    val uiState: StateFlow<FaceVerificationUiState> = _uiState.asStateFlow()

    private val faceEngine = FaceAnalysisEngine(application.applicationContext)
    private val identityAnalyzer = FaceIdentityAnalyzer(application.applicationContext)

    private var lastFrameBitmap: Bitmap? = null

    private val _verificationEvents = MutableSharedFlow<FaceCaptureResult>()
    val verificationEvents = _verificationEvents.asSharedFlow()

    private var isAutoCaptured = false
    private var matchingFrameCount = 0 // 연속 일치 프레임 카운터
    private val REQUIRED_MATCHING_FRAMES = 10 // 약 0.3~0.5초간 유지되어야 함

    init {
        faceEngine.onResult = { result ->
            lastFrameBitmap?.let { bitmap ->
                val isValid = identityAnalyzer.checkIdentity(bitmap, result)
                val similarity = identityAnalyzer.getSimilarity(bitmap, result)
                _uiState.update {
                    it.copy(
                        status = if (isValid) FaceVerificationStatus.READY else FaceVerificationStatus.MISMATCH,
                        similarityScore = similarity,
                    )
                }

                // 90% 이상 일치 시 0.5초 정도 연속성을 확인하여 오탑(False Positive) 방지
                if (similarity >= 0.90f) {
                    matchingFrameCount++
                } else {
                    matchingFrameCount = 0
                }

                if (matchingFrameCount >= REQUIRED_MATCHING_FRAMES && !isAutoCaptured) {
                    isAutoCaptured = true
                    viewModelScope.launch {
                        _verificationEvents.emit(FaceCaptureResult.MATCHED)
                    }
                }
            }
        }
    }

    fun analyzeFrame(bitmap: Bitmap, rotation: Int, timestamp: Long) {
        val upright = bitmap.rotateToUpright(rotation)
        lastFrameBitmap = upright
        faceEngine.analyze(upright, 0, timestamp)
    }

    fun setReferenceProfile(profile: List<Float>) {
        identityAnalyzer.setReferenceProfile(profile)
    }

    fun onCaptureClick(): FaceCaptureResult {
        return if (_uiState.value.status == FaceVerificationStatus.READY) {
            FaceCaptureResult.MATCHED
        } else {
            FaceCaptureResult.MISMATCH
        }
    }

    fun reset() {
        identityAnalyzer.reset()
        _uiState.update { it.copy(status = FaceVerificationStatus.READY) }
    }

    override fun onCleared() {
        super.onCleared()
        faceEngine.close()
    }
}
