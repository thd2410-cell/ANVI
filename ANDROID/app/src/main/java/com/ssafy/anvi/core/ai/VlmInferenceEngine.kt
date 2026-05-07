package com.ssafy.anvi.core.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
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

    val isReady: Boolean get() = engine != null

    /**
     * 모델 초기화 메소드
     */
    suspend fun initialize() {
        if (engine != null) return // 이미 초기화되었다면 중복 로드 방지
        
        withContext(Dispatchers.IO) {
            try {
                val modelName = "gemma-4-E2B-it.litertlm"
                val modelFile = File(context.filesDir, modelName)
                
                Log.e(TAG, "Gemma VLM 초기화 시도... 경로: ${modelFile.absolutePath}")
                
                if (!modelFile.exists()) {
                    Log.e(TAG, "에러: 모델 파일이 존재하지 않습니다.")
                    return@withContext
                }
                
                Log.e(TAG, "모델 파일 발견. 크기: ${modelFile.length()} bytes. 로딩 시작...")

                // visionBackend 가 EngineConfig 에 명시되어야 이미지 입력 처리 가능.
                // backend (텍스트 디코더) 와 별도 필드 — 누락 시 이미지 input 에서 SIGSEGV.
                val config = EngineConfig(
                    modelPath = modelFile.absolutePath,
                    backend = Backend.CPU(),
                    visionBackend = Backend.GPU(),
                    cacheDir = context.cacheDir.absolutePath,
                )
                val engineInstance = Engine(config)
                engineInstance.initialize()
                
                engine = engineInstance
                Log.e(TAG, "Gemma VLM 초기화 완료!")
            } catch (e: Exception) {
                Log.e(TAG, "초기화 중 오류 발생: ${e.message}", e)
            }
        }
    }

    /**
     * VLM 모델에 텍스트 프롬프트와 이미지를 함께 전달하여 결과를 받아옵니다.
     *
     * SDK v0.11+ Conversation API 사용 — 이미지 preprocess 가 자동으로 처리됨.
     * 매 호출마다 단발성 conversation 을 만들고 닫음 (대화 컨텍스트 유지 안 함).
     */
    suspend fun generateResponse(prompt: String, image: Bitmap? = null): String {
        return withContext(Dispatchers.IO) {
            val vlm = engine ?: return@withContext "Error: 엔진 초기화 안됨. 모델 로딩 중이거나 파일이 없습니다."

            Log.d(TAG, "VLM 추론 요청 (이미지: ${image != null})")
            try {
                vlm.createConversation().use { conversation ->
                    val contents = if (image != null) {
                        // VLM 입력 크기 표준 (448x448) 으로 리사이즈 후 JPEG 인코딩
                        val targetSize = 448
                        val scaledBitmap = Bitmap.createScaledBitmap(image, targetSize, targetSize, true)
                        val stream = ByteArrayOutputStream()
                        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                        val byteArray = stream.toByteArray()
                        if (scaledBitmap != image) scaledBitmap.recycle()
                        Contents.of(Content.ImageBytes(byteArray), Content.Text(prompt))
                    } else {
                        Contents.of(Content.Text(prompt))
                    }

                    val result = conversation.sendMessage(contents).toString()
                    Log.d(TAG, "VLM 응답 완료: \n$result")
                    result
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
