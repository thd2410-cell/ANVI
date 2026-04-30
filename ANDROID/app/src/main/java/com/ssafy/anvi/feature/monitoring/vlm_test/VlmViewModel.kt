package com.ssafy.anvi.feature.monitoring.vlm_test

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.ai.VlmInferenceEngine
import kotlinx.coroutines.launch

/**
 * VLM 테스트 화면의 상태를 관리하는 ViewModel입니다. (Spring의 Controller + State 느낌)
 */
class VlmViewModel(application: Application) : AndroidViewModel(application) {

    private val vlmEngine = VlmInferenceEngine(application)
    
    // UI 상태 변수들
    var isInitializing by mutableStateOf(false)
    var isThinking by mutableStateOf(false)
    var vlmResponse by mutableStateOf("VLM 답변이 여기에 표시됩니다.")
    var message by mutableStateOf("모델을 먼저 초기화해주세요 (2~3GB 로드 필요)")

    /**
     * VLM 엔진을 메모리에 로드합니다. (최초 1회 필수)
     */
    fun initializeVlm() {
        viewModelScope.launch {
            isInitializing = true
            message = "모델 로딩 중... (GPU 가속 준비 중)"
            vlmEngine.initialize()
            isInitializing = false
            message = "모델 로드 완료! 이제 테스트할 수 있습니다."
        }
    }

    /**
     * 동적으로 생성된 쿼리를 VLM 엔진에 전달하여 판단 결과를 받아옵니다.
     */
    fun checkProctoring(prompt: String) {
        viewModelScope.launch {
            isThinking = true
            vlmResponse = "Gemma가 분석 중입니다..."
            try {
                val result = vlmEngine.generateResponse(prompt)
                vlmResponse = result
            } catch (e: Exception) {
                vlmResponse = "에러: 모델 초기화를 먼저 진행해주세요!\n(또는 처리 중 예외 발생: ${e.message})"
            } finally {
                isThinking = false
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        vlmEngine.close()
    }
}
