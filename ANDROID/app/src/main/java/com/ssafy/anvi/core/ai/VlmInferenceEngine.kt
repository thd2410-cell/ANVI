package com.ssafy.anvi.core.ai

import java.io.File
import android.content.Context
import android.util.Log
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.InputData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * 사용자 얼굴 및 상황에 대한 VLM 입력을 처리하는 LiteRT-LM 엔진 싱글톤 (또는 일반 객체)
 * 스프링 부트의 @Service 컴포넌트와 같이 핵심 비즈니스(AI) 로직을 전담합니다.
 */
class VlmInferenceEngine(private val context: Context) {
    
    private var engine: Engine? = null
    
    private val TAG = "VlmInferenceEngine"

    /**
     * 모델 초기화 메소드
     * VLM은 일반 AI와 달리 토큰 공간(KV-Cache)과 가중치를 GPU/NPU 메모리에 올리는 작업이 무거워, 
     * UI 스레드를 막지 않도록 IO 디스패처에서 실행됩니다.
     */
    suspend fun initialize() {
        withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Gemma VLM 초기화 시작...")
                val modelName = "gemma-4-E2B-it.litertlm"
                val modelFile = File(context.filesDir, modelName)
                
                // 앱 최초 실행 시 ModelDownloader를 통해 받아온 파일을 확인
                if (!modelFile.exists() || modelFile.length() < 1000L) {
                    throw IllegalStateException("모델 파일이 내부 저장소에 없습니다. 다운로드를 먼저 진행하세요.")
                }

                val modelPath = modelFile.absolutePath
                val config = EngineConfig(modelPath = modelPath)
                val engineInstance = Engine(config)
                engineInstance.initialize()
                
                engine = engineInstance
                Log.d(TAG, "Gemma VLM 초기화 완료!")
            } catch (e: Exception) {
                Log.e(TAG, "초기화 중 오류 발생: ${e.message}")
            }
        }
    }

    /**
     * VLM 모델에 텍스트 프롬프트(이후엔 이미지 포함)를 전달하여 결과를 받아옵니다.
     */
    suspend fun generateResponse(prompt: String): String {
        return withContext(Dispatchers.IO) {
            val vlm = engine ?: throw IllegalStateException("엔진 초기화 안됨. initialize()를 먼저 호출하세요.")
            
            Log.d(TAG, "생성 요청: $prompt")
            try {
                // Session을 생성하여 추론을 수행합니다. (중복 세션 생성 방지)
                val session = vlm.createSession()
                try {
                    val inputData = listOf(InputData.Text(prompt))
                    val result = session.generateContent(inputData)
                    Log.d(TAG, "생성 완료: $result")
                    result
                } finally {
                    session.close()
                }
            } catch (e: Exception) {
                Log.e(TAG, "추론 중 에러: ${e.message}")
                "Error generating response: ${e.javaClass.simpleName} - ${e.message}"
            }
        }
    }

    /**
     * 스프링의 @PreDestroy 처럼 앱 종료 시 메모리 누수 방지를 위해 엔진 파괴
     */
    fun close() {
        engine?.close()
        engine = null
    }
}
