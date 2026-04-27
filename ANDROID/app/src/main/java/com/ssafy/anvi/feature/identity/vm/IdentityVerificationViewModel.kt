package com.ssafy.anvi.feature.identity.vm

import android.app.Application
import android.graphics.Bitmap
import androidx.lifecycle.AndroidViewModel
import com.ssafy.anvi.core.ai.rotateToUpright
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.identity.model.GuideStatus
import com.ssafy.anvi.feature.identity.model.IdentityUiState
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector
import com.ssafy.anvi.core.ai.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class IdentityVerificationViewModel(
    application: Application
) : AndroidViewModel(application) {
    private val _uiState = MutableStateFlow(IdentityUiState())
    val uiState: StateFlow<IdentityUiState> = _uiState.asStateFlow()

    private val detector = ObjectDetector(application.applicationContext)
    private val faceEngine = FaceAnalysisEngine(application.applicationContext)
    private val identityAnalyzer = FaceIdentityAnalyzer(application.applicationContext)
    private val ocrEngine = OcrAnalysisEngine()
    private val vlmEngine = VlmInferenceEngine(application)
    private val queryGenerator = IdentityQueryGenerator()

    private var lastExtractedProfile: List<Float>? = null
    private var lastIdCardBitmap: Bitmap? = null

    init {
        detector.onDetections = { results ->
            val bestDetection = results.maxByOrNull { it.score }
            if (bestDetection != null && bestDetection.score > 0.4f) {
                val area = (bestDetection.xmax - bestDetection.xmin) * (bestDetection.ymax - bestDetection.ymin)
                val status = when {
                    area < 0.15f -> GuideStatus.TOO_FAR
                    area > 0.60f -> GuideStatus.TOO_CLOSE
                    else -> GuideStatus.READY
                }
                setGuideStatus(status)
            } else {
                setGuideStatus(GuideStatus.NOT_FOUND)
            }
        }

        faceEngine.onResult = { result ->
            // 신분증 사진에서 얼굴 프로필 추출 (TFLite 임베딩 사이즈의 FloatArray)
            lastIdCardBitmap?.let { bitmap ->
                val profile = identityAnalyzer.extractProfileFromBitmap(bitmap, result)
                if (profile != null) {
                    lastExtractedProfile = profile
                    _uiState.update { it.copy(isFacePhotoDetected = true) }
                }
            }
        }
    }

    fun analyzeFrame(bitmap: Bitmap, rotation: Int, timestamp: Long) {
        detector.detect(bitmap, rotation)  // ObjectDetector가 내부에서 rotation 직접 처리
        val upright = bitmap.rotateToUpright(rotation)
        faceEngine.analyze(upright, 0, timestamp)
        lastIdCardBitmap = upright
    }

    fun captureIdCardProfile(): List<Float>? {
        // 현재 가장 최근에 추출된 얼굴 프로필을 반환
        return lastExtractedProfile
    }

    fun refreshGuide() {
        _uiState.update { it.copy(isRefreshing = true) }
        _uiState.update { it.copy(isRefreshing = false) }
    }

    fun setGuideStatus(status: GuideStatus) {
        _uiState.update { 
            it.copy(
                guideStatus = status,
                guideText = status.toGuideMessage(),
            )
        }
    }

    fun processIdWithVlm(onDone: () -> Unit) {
        val bitmap = lastIdCardBitmap ?: return
        
        viewModelScope.launch {
            _uiState.update { it.copy(isRefreshing = true) } // 로딩 상태 재활용 또는 신규 필드 사용
            
            try {
                // 1. ML Kit으로 이미지에서 RAW Text 1차 추출
                val rawText = ocrEngine.extractText(bitmap, 0)
                
                // 2. VLM 초기화
                vlmEngine.initialize() 
                
                // 3. 추출된 RAW Text를 기반으로 프롬프트 생성 (Gemma 4 Text-Only 모델 대응)
                val prompt = queryGenerator.generateOcrQuery(rawText)
                
                // 4. VLM에 텍스트 질의하여 정제된 포맷 반환 (이미지 파라미터 제외)
                val response = vlmEngine.generateResponse(prompt)
                
                // 5. 정규식 파싱
                val (name, birth) = queryGenerator.parseResponse(response)
                
                _uiState.update { 
                    it.copy(
                        isOcrConfirmed = true,
                        ocrName = name,
                        ocrResidentIdMasked = birth,
                        isRefreshing = false
                    )
                }
                onDone()
            } catch (e: Exception) {
                _uiState.update { it.copy(isRefreshing = false) }
            }
        }
    }

    fun resetOcr() {
        _uiState.update { it.copy(isOcrConfirmed = false) }
        lastExtractedProfile = null
    }

    override fun onCleared() {
        super.onCleared()
        detector.close()
        faceEngine.close()
    }
}

private fun GuideStatus.toGuideMessage(): String {
    return when (this) {
        GuideStatus.READY -> "신분증을 가이드 라인에 맞춰주세요"
        GuideStatus.DETECTING -> "신분증 판독중입니다..."
        GuideStatus.TOO_FAR -> "신분증을 더 가까이 가져와 주세요"
        GuideStatus.TOO_CLOSE -> "신분증을 조금 멀리 떨어뜨려 주세요"
        GuideStatus.TILTED -> "신분증 각도를 수평으로 맞춰주세요"
        GuideStatus.DARK -> "밝은 곳에서 다시 시도해주세요"
        GuideStatus.NOT_FOUND -> "가이드 라인 안에 신분증을 넣어주세요"
    }
}
