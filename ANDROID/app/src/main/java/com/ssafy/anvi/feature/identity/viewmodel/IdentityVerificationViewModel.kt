package com.ssafy.anvi.feature.identity.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.ai.IdCardDetector
import com.ssafy.anvi.core.ai.IdentityQueryGenerator
import com.ssafy.anvi.core.ai.OcrAnalysisEngine
import com.ssafy.anvi.core.ai.VlmInferenceEngine
import com.ssafy.anvi.core.ai.face.FaceReferenceStore
import com.ssafy.anvi.core.ai.face.FaceVerificationPipeline
import com.ssafy.anvi.core.ai.rotateToUpright
import com.ssafy.anvi.feature.identity.model.IdentityTestMode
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
    private val vlmEngine = VlmInferenceEngine(application)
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

    init {
        detector.setOnDetectionResultListener { isDetected ->
            if (isDetected != _uiState.value.isFacePhotoDetected) {
                _uiState.update { it.copy(isFacePhotoDetected = isDetected) }
            }
        }
        // VLM 선제적 초기화 시작
        viewModelScope.launch {
            Log.e("IdentityVM", "VLM 엔진 선제적 초기화 시작...")
            vlmEngine.initialize()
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
            // 엔진이 아직 로드되지 않았다면 추론 직전에 다시 시도
            if (!vlmEngine.isReady) {
                Log.e("IdentityVM", "VLM 엔진이 준비되지 않아 재초기화를 시도합니다...")
                vlmEngine.initialize()
            }

            _uiState.update { it.copy(isRefreshing = true, isProcessing = true) }

            try {
                val currentMode = _uiState.value.testMode
                Log.e("IdentityVM", "현재 모드: ${currentMode.name}")
                
                var finalName = ""
                var finalBirth = ""

                val referenceJob = async(Dispatchers.Default) {
                    val pipeline = facePipeline
                    if (pipeline == null) {
                        FaceReferenceStore.markFailure("얼굴 인증 자산이 로드되지 않았습니다 (assets 누락)")
                        null
                    } else {
                        runCatching { pipeline.computeReference(bitmap) }
                            .onFailure {
                                Log.e("IdentityVM", "reference 임베딩 추출 실패: ${it.message}")
                                FaceReferenceStore.markFailure("임베딩 추출 중 오류: ${it.message ?: "unknown"}")
                            }
                            .getOrNull()
                    }
                }

                when (currentMode) {
                    IdentityTestMode.OCR_ONLY -> {
                        val rawText = ocrEngine.extractText(bitmap, 0)
                        Log.e("IdentityVM", "OCR 원문: [$rawText]")
                        val (name, birth) = queryGenerator.parseResponse(rawText)
                        finalName = name
                        finalBirth = birth
                    }
                    IdentityTestMode.OCR_VLM_MIX -> {
                        val rawText = ocrEngine.extractText(bitmap, 0)
                        Log.e("IdentityVM", "MIX 모드 OCR 결과: [$rawText]")
                        val response = vlmEngine.generateResponse(
                            prompt = queryGenerator.generateOcrQuery(rawText)
                        )
                        Log.e("IdentityVM", "MIX 모드 VLM 결과: [$response]")
                        val (name, birth) = queryGenerator.parseResponse(response, rawText)
                        finalName = name
                        finalBirth = birth
                    }
                }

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

    fun setTestMode(mode: IdentityTestMode) {
        _uiState.update { it.copy(testMode = mode) }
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
}
