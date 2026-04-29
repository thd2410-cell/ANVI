package com.ssafy.anvi.feature.identity.face.vm

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import com.ssafy.anvi.feature.identity.face.model.FaceCaptureResult
import com.ssafy.anvi.feature.identity.face.model.FaceVerificationStatus
import com.ssafy.anvi.feature.identity.face.model.FaceVerificationUiState
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * 라이브 얼굴 인증 ViewModel — 새 얼굴 매칭 모듈 도입 전 빈 스캐폴드.
 * 카메라 프레임은 들어오지만 매칭 로직은 추후 RetinaFace + ArcFace 기반으로 재구현 예정.
 */
class FaceVerificationViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(FaceVerificationUiState())
    val uiState: StateFlow<FaceVerificationUiState> = _uiState.asStateFlow()

    private val _verificationEvents = MutableSharedFlow<FaceCaptureResult>()
    val verificationEvents = _verificationEvents.asSharedFlow()

    fun analyzeFrame(bitmap: Bitmap, rotation: Int, timestamp: Long) {
        // TODO: 새 얼굴 매칭 파이프라인(RetinaFace 검출 → 정렬 → ArcFace 임베딩 → 시퀀스 검증)으로 교체
    }

    fun onCaptureClick(): FaceCaptureResult {
        return if (_uiState.value.status == FaceVerificationStatus.READY) {
            FaceCaptureResult.MATCHED
        } else {
            FaceCaptureResult.MISMATCH
        }
    }

    fun reset() {
        _uiState.update {
            it.copy(
                status = FaceVerificationStatus.READY,
                similarityScore = 0f,
            )
        }
    }
}
