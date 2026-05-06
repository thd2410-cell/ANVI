package com.ssafy.anvi.feature.identity.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.ai.face.BlinkDetector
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
    private val blinkDetector = BlinkDetector()
    private val analyzing = AtomicBoolean(false)
    private var lastSampleAtNs = 0L
    private var decisionEmitted = false
    private var lastLoggedFailure: String? = null

    private val _uiState = MutableStateFlow(
        FaceVerificationUiState(
            targetFrames = FaceVerificationConfig.SEQ_TARGET,
            isReferenceReady = FaceReferenceStore.embedding != null,
            referenceFailureReason = FaceReferenceStore.lastFailureReason,
            blinkRequired = FaceVerificationConfig.BLINK_REQUIRED,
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
            if (failure != lastLoggedFailure) {
                Log.w(TAG, "reference 임베딩 없음 — failure=$failure")
                lastLoggedFailure = failure
            }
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
                        // 시퀀스 5장이 모이기 전에만 add — 그 이후에는 깜빡임만 기다린다.
                        if (!verifier.isComplete()) {
                            verifier.add(outcome.cosine)
                        }
                        blinkDetector.update(outcome.leftEyeOpen, outcome.rightEyeOpen)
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
                                blinkCount = blinkDetector.blinkCount,
                                blinkSatisfied = blinkDetector.isSatisfied(),
                            )
                        }
                        if (verifier.isComplete()) {
                            val embeddingPassed = verifier.decide()
                            val livenessPassed = blinkDetector.isSatisfied()
                            // 임베딩이 통과했는데 깜빡임이 부족하면 emit 보류 — 사용자가 깜빡일 때까지 대기.
                            // 그 외 (임베딩 fail, 또는 둘 다 통과) 는 즉시 결정.
                            if (embeddingPassed && !livenessPassed) {
                                return@launch
                            }
                            val passed = embeddingPassed && livenessPassed
                            decisionEmitted = true
                            Log.i(
                                TAG,
                                "시퀀스 판정 — passed=$passed (embedding=$embeddingPassed, liveness=$livenessPassed, blinks=${blinkDetector.blinkCount}) snapshot=$snapshot"
                            )
                            _verificationEvents.emit(
                                if (passed) FaceCaptureResult.MATCHED else FaceCaptureResult.MISMATCH
                            )
                        }
                    }
                    is MatchOutcome.Rejected -> {
                        // 검출 자체는 됐을 수 있으니 깜빡임은 갱신.
                        blinkDetector.update(outcome.leftEyeOpen, outcome.rightEyeOpen)
                        _uiState.update {
                            it.copy(
                                similarityScore = 0f,
                                faceAreaRatio = outcome.faceAreaRatio,
                                rejectReason = outcome.reason,
                                isReferenceReady = true,
                                blinkCount = blinkDetector.blinkCount,
                                blinkSatisfied = blinkDetector.isSatisfied(),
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
        // 시퀀스 임베딩 PASS + 라이브니스(깜빡임) PASS 동시 만족 시에만 MATCHED.
        return if (verifier.isComplete() && verifier.decide() && blinkDetector.isSatisfied()) {
            FaceCaptureResult.MATCHED
        } else {
            FaceCaptureResult.MISMATCH
        }
    }

    fun reset() {
        verifier.reset()
        blinkDetector.reset()
        decisionEmitted = false
        lastSampleAtNs = 0L
        lastLoggedFailure = null
        _uiState.update {
            FaceVerificationUiState(
                status = FaceVerificationStatus.READY,
                targetFrames = FaceVerificationConfig.SEQ_TARGET,
                isReferenceReady = FaceReferenceStore.embedding != null,
                referenceFailureReason = FaceReferenceStore.lastFailureReason,
                blinkRequired = FaceVerificationConfig.BLINK_REQUIRED,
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
