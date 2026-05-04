package com.ssafy.anvi.feature.identity.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.ai.face.FaceReferenceStore
import com.ssafy.anvi.core.ai.face.FaceVerificationConfig
import com.ssafy.anvi.core.ai.face.FaceVerificationPipeline
import com.ssafy.anvi.core.ai.face.MatchOutcome
import com.ssafy.anvi.core.ai.face.SequenceVerifier
import com.ssafy.anvi.core.ai.rotateToUpright
import com.ssafy.anvi.feature.identity.model.FaceCaptureResult
import com.ssafy.anvi.feature.identity.model.FaceVerificationStatus
import com.ssafy.anvi.feature.identity.model.FaceVerificationUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

class FaceVerificationViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val pipeline: FaceVerificationPipeline? = try {
        FaceVerificationPipeline(application)
    } catch (e: Throwable) {
        Log.e(TAG, "FaceVerificationPipeline 초기화 실패 (자산 누락 가능): ${e.message}")
        null
    }

    private val verifier = SequenceVerifier()
    private val analyzing = AtomicBoolean(false)
    private var lastSampleAtNs = 0L
    private var decisionEmitted = false

    private val _uiState = MutableStateFlow(
        FaceVerificationUiState(
            targetFrames = FaceVerificationConfig.SEQ_TARGET,
            isReferenceReady = FaceReferenceStore.embedding != null,
            referenceFailureReason = FaceReferenceStore.lastFailureReason,
        )
    )
    val uiState: StateFlow<FaceVerificationUiState> = _uiState.asStateFlow()

    private val _verificationEvents = MutableSharedFlow<FaceCaptureResult>()
    val verificationEvents = _verificationEvents.asSharedFlow()

    fun analyzeFrame(bitmap: Bitmap, rotation: Int, timestamp: Long) {
        if (decisionEmitted) return
        if (pipeline == null) return

        val now = timestamp
        if (now - lastSampleAtNs < FaceVerificationConfig.SAMPLE_INTERVAL_NS) return

        val reference = FaceReferenceStore.embedding ?: run {
            val failure = FaceReferenceStore.lastFailureReason
            Log.w(TAG, "reference 임베딩 없음 — failure=$failure")
            _uiState.update {
                it.copy(
                    rejectReason = "신분증을 먼저 촬영해 주세요",
                    isReferenceReady = false,
                    referenceFailureReason = failure,
                )
            }
            return
        }

        if (!analyzing.compareAndSet(false, true)) return
        lastSampleAtNs = now

        viewModelScope.launch(Dispatchers.Default) {
            try {
                val upright = bitmap.rotateToUpright(rotation)
                when (val outcome = pipeline.matchOnce(upright, reference)) {
                    is MatchOutcome.Score -> {
                        verifier.add(outcome.cosine)
                        val snapshot = verifier.snapshot()
                        _uiState.update {
                            it.copy(
                                status = FaceVerificationStatus.ANALYZING,
                                similarityScore = outcome.cosine,
                                acceptedFrames = snapshot.accepted,
                                passingFrames = snapshot.passing,
                                medianScore = snapshot.median,
                                minScore = snapshot.min,
                                stdScore = snapshot.std,
                                faceAreaRatio = outcome.faceAreaRatio,
                                rejectReason = null,
                                isReferenceReady = true,
                            )
                        }
                        if (verifier.isComplete()) {
                            val passed = verifier.decide()
                            decisionEmitted = true
                            Log.i(TAG, "시퀀스 판정 — passed=$passed snapshot=$snapshot")
                            _verificationEvents.emit(
                                if (passed) FaceCaptureResult.MATCHED else FaceCaptureResult.MISMATCH
                            )
                        }
                    }
                    is MatchOutcome.Rejected -> {
                        _uiState.update {
                            it.copy(
                                similarityScore = 0f,
                                faceAreaRatio = outcome.faceAreaRatio,
                                rejectReason = outcome.reason,
                                isReferenceReady = true,
                            )
                        }
                    }
                }
            } catch (e: Throwable) {
                Log.e(TAG, "라이브 매칭 처리 중 오류: ${e.message}", e)
            } finally {
                analyzing.set(false)
            }
        }
    }

    fun onCaptureClick(): FaceCaptureResult {
        return if (verifier.isComplete() && verifier.decide()) {
            FaceCaptureResult.MATCHED
        } else if (_uiState.value.passingFrames >= 1) {
            FaceCaptureResult.MATCHED
        } else {
            FaceCaptureResult.MISMATCH
        }
    }

    fun reset() {
        verifier.reset()
        decisionEmitted = false
        lastSampleAtNs = 0L
        _uiState.update {
            FaceVerificationUiState(
                status = FaceVerificationStatus.READY,
                targetFrames = FaceVerificationConfig.SEQ_TARGET,
                isReferenceReady = FaceReferenceStore.embedding != null,
                referenceFailureReason = FaceReferenceStore.lastFailureReason,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        pipeline?.close()
    }

    companion object {
        private const val TAG = "FaceVerificationVM"
    }
}
