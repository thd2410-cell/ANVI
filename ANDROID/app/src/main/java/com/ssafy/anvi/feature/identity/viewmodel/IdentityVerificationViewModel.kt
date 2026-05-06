package com.ssafy.anvi.feature.identity.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Rect
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.ai.IdCardDetector
import com.ssafy.anvi.core.ai.IdentityQueryGenerator
import com.ssafy.anvi.core.ai.OcrAnalysisEngine
import com.ssafy.anvi.core.ai.face.FaceReferenceStore
import com.ssafy.anvi.core.ai.face.FaceVerificationPipeline
import com.ssafy.anvi.core.ai.rotateToUpright
import com.ssafy.anvi.feature.identity.model.IdentityUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class IdentityVerificationViewModel(application: Application) : AndroidViewModel(application) {

    private val ocrEngine = OcrAnalysisEngine()
    private val queryGenerator = IdentityQueryGenerator()
    private val detector = IdCardDetector()
    private val facePipeline: FaceVerificationPipeline? = try {
        FaceVerificationPipeline(application)
    } catch (e: Throwable) {
        Log.e("IdentityVM", "FaceVerificationPipeline 초기화 실패 (자산 누락 가능): ${e.message}")
        null
    }

    private val _uiState = MutableStateFlow(IdentityUiState())
    val uiState: StateFlow<IdentityUiState> = _uiState.asStateFlow()

    private var lastIdCardBitmap: Bitmap? = null
    private var lastIdCardFaceBbox: Rect? = null

    init {
        detector.setOnDetectionResultListener { isDetected, bbox ->
            if (isDetected != _uiState.value.isFacePhotoDetected) {
                _uiState.update { it.copy(isFacePhotoDetected = isDetected) }
            }
            if (bbox != null) lastIdCardFaceBbox = bbox
        }
    }

    fun analyzeFrame(bitmap: Bitmap, rotation: Int, timestamp: Long) {
        detector.detect(bitmap, rotation)
        val upright = bitmap.rotateToUpright(rotation)
        lastIdCardBitmap = upright
    }

    fun processIdWithVlm(onDone: () -> Unit) {
        Log.e("IdentityVM", "#############################################")
        Log.e("IdentityVM", "!!! SHUTTER CLICKED: processIdWithVlm !!!")
        Log.e("IdentityVM", "#############################################")

        val bitmap = lastIdCardBitmap
        if (bitmap == null) {
            Log.e("IdentityVM", "에러: 캡처된 이미지가 없습니다.")
            return
        }

        val startTime = System.currentTimeMillis()
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true, isProcessing = true) }

            try {
                val referenceInput = lastIdCardFaceBbox?.let { cropAroundBbox(bitmap, it) } ?: bitmap
                val referenceJob = async(Dispatchers.Default) {
                    val pipeline = facePipeline
                    if (pipeline == null) {
                        FaceReferenceStore.markFailure("얼굴 인증 자산이 로드되지 않았습니다 (assets 누락)")
                        null
                    } else {
                        runCatching { pipeline.computeReference(referenceInput) }
                            .onFailure {
                                Log.e("IdentityVM", "reference 임베딩 추출 실패: ${it.message}")
                                FaceReferenceStore.markFailure("임베딩 추출 중 오류: ${it.message ?: "unknown"}")
                            }
                            .getOrNull()
                    }
                }

                val rawText = ocrEngine.extractText(bitmap, 0)
                Log.e("IdentityVM", "OCR 원문: [$rawText]")
                val (finalName, finalBirth) = queryGenerator.parseResponse(rawText)

                val referenceEmbedding = withContext(Dispatchers.Default) { referenceJob.await() }
                FaceReferenceStore.embedding = referenceEmbedding
                Log.e(
                    "IdentityVM",
                    "reference 임베딩: ${if (referenceEmbedding != null) "추출 성공 (dim=${referenceEmbedding.size})" else "추출 실패 — 라이브 단계는 fallback"}"
                )

                Log.e("IdentityVM", "최종 추출 결과 -> 이름: $finalName, 생년월일: $finalBirth")

                _uiState.update {
                    it.copy(
                        isRefreshing = false,
                        isProcessing = false,
                        ocrName = finalName,
                        ocrResidentIdMasked = finalBirth,
                        latencyMs = System.currentTimeMillis() - startTime
                    )
                }
                onDone()
            } catch (e: Exception) {
                Log.e("IdentityVM", "처리 중 심각한 에러 발생: ${e.message}", e)
                _uiState.update { it.copy(isRefreshing = false, isProcessing = false) }
            }
        }
    }

    fun resetOcr() {
        _uiState.update {
            it.copy(
                ocrName = "",
                ocrResidentIdMasked = "",
                isOcrConfirmed = false,
                latencyMs = 0
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        facePipeline?.close()
    }

    // ML Kit이 잡은 신분증 안 얼굴 bbox 주변을 1.5x로 padding 해 crop.
    // 카메라 전체 프레임 안에 작은 신분증, 그 안에 더 작은 얼굴 사진(면적 ~3%)이라 BlazeFace short-range가 검출 못 하는 문제 회피.
    private fun cropAroundBbox(src: Bitmap, bbox: Rect): Bitmap {
        val padW = bbox.width() / 2
        val padH = bbox.height() / 2
        val left = (bbox.left - padW).coerceAtLeast(0)
        val top = (bbox.top - padH).coerceAtLeast(0)
        val right = (bbox.right + padW).coerceAtMost(src.width)
        val bottom = (bbox.bottom + padH).coerceAtMost(src.height)
        val w = (right - left).coerceAtLeast(1)
        val h = (bottom - top).coerceAtLeast(1)
        return Bitmap.createBitmap(src, left, top, w, h)
    }
}
