package com.ssafy.anvi.core.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.InputData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File

/**
 * 사용자 얼굴 및 상황에 대한 VLM 입력을 처리하는 LiteRT-LM 엔진
 */
class VlmInferenceEngine(private val context: Context) {
    
    private var engine: Engine? = null
    private val TAG = "VlmInferenceEngine"

    /**
     * 모델 초기화 메소드
     */
    suspend fun initialize() {
        if (engine != null) return // 이미 초기화되었다면 중복 로드 방지
        
        withContext(Dispatchers.IO) {
            try {
                Log.d(TAG, "Gemma VLM 초기화 시작...")
                val modelName = "gemma-4-E2B-it.litertlm"
                val modelFile = File(context.filesDir, modelName)
                
                if (!modelFile.exists() || modelFile.length() < 1000L) {
                    throw IllegalStateException("모델 파일이 없습니다.")
                }

                val config = EngineConfig(modelPath = modelFile.absolutePath)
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
     * VLM 모델에 텍스트 프롬프트와 이미지를 함께 전달하여 결과를 받아옵니다.
     */
    suspend fun generateResponse(prompt: String, image: Bitmap? = null): String {
        return withContext(Dispatchers.IO) {
            val vlm = engine ?: throw IllegalStateException("엔진 초기화 안됨.")
            
            Log.d(TAG, "VLM 추론 요청 (이미지: ${image != null})")
            try {
                val session = vlm.createSession()
                try {
                    val inputData = mutableListOf<InputData>()
                    
                    image?.let {
                        // Bitmap을 ByteArray(JPEG)로 변환 (LiteRT-LM은 ByteArray를 기대함)
                        val stream = ByteArrayOutputStream()
                        it.compress(Bitmap.CompressFormat.JPEG, 80, stream)
                        val byteArray = stream.toByteArray()
                        inputData.add(InputData.Image(byteArray))
                    }
                    inputData.add(InputData.Text(prompt))
                    
                    val result = session.generateContent(inputData)
                    Log.d(TAG, "VLM 응답 완료: \n$result")
                    result
                } finally {
                    session.close()
                }
            } catch (e: Exception) {
                Log.e(TAG, "VLM 에러: ${e.message}")
                "Error: ${e.message}"
            }
        }
    }

    fun close() {
        engine?.close()
        engine = null
    }
}
