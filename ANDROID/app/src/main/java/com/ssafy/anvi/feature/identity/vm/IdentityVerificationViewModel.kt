package com.ssafy.anvi.feature.identity.vm

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.ai.IdCardDetector
import com.ssafy.anvi.core.ai.IdentityQueryGenerator
import com.ssafy.anvi.core.ai.OcrAnalysisEngine
import com.ssafy.anvi.core.ai.VlmInferenceEngine
import com.ssafy.anvi.core.ai.rotateToUpright
import com.ssafy.anvi.feature.identity.model.IdentityTestMode
import com.ssafy.anvi.feature.identity.model.IdentityUiState
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class IdentityVerificationViewModel(application: Application) : AndroidViewModel(application) {

    private val ocrEngine = OcrAnalysisEngine()
    private val vlmEngine = VlmInferenceEngine(application)
    private val queryGenerator = IdentityQueryGenerator()
    private val detector = IdCardDetector()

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
            _uiState.update { it.copy(isRefreshing = true, isProcessing = true) }

            try {
                val currentMode = _uiState.value.testMode
                Log.e("IdentityVM", "현재 모드: ${currentMode.name}")
                
                var finalName = ""
                var finalBirth = ""

                when (currentMode) {
                    IdentityTestMode.OCR_ONLY -> {
                        val rawText = ocrEngine.extractText(bitmap, 0)
                        Log.e("IdentityVM", "OCR 원문: [$rawText]")
                        val (name, birth) = queryGenerator.parseResponse(rawText)
                        finalName = name
                        finalBirth = birth
                    }
                    IdentityTestMode.VLM_ONLY -> {
                        Log.e("IdentityVM", "VLM 추론 시작 (약 5~10초 소요)...")
                        val response = vlmEngine.generateResponse(
                            prompt = queryGenerator.generateVlmQuery(),
                            image = bitmap
                        )
                        Log.e("IdentityVM", "VLM 결과 원문: [$response]")
                        val (name, birth) = queryGenerator.parseResponse(response)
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
                        val (name, birth) = queryGenerator.parseResponse(response)
                        finalName = name
                        finalBirth = birth
                    }
                }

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
}
