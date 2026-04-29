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

    val isReady: Boolean get() = engine != null

    /**
     * 모델 초기화 메소드
     */
    suspend fun initialize() {
        if (engine != null) return // 이미 초기화되었다면 중복 로드 방지
        
        withContext(Dispatchers.IO) {
            try {
                Log.e(TAG, "Gemma VLM 초기화 시작...")
                val modelName = "gemma-4-E2B-it.litertlm"
                val modelFile = File(context.filesDir, modelName)
                
                if (!modelFile.exists()) {
                    Log.e(TAG, "에러: 모델 파일이 존재하지 않습니다. (${modelFile.absolutePath})")
                    return@withContext
                }
                
                if (modelFile.length() < 1000L) {
                    Log.e(TAG, "에러: 모델 파일이 너무 작습니다(손상 가능성).")
                    return@withContext
                }

                val config = EngineConfig(modelPath = modelFile.absolutePath)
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
     */
    suspend fun generateResponse(prompt: String, image: Bitmap? = null): String {
        return withContext(Dispatchers.IO) {
            val vlm = engine ?: return@withContext "Error: 엔진 초기화 안됨. 모델 로딩 중이거나 파일이 없습니다."
            
            Log.d(TAG, "VLM 추론 요청 (이미지: ${image != null})")
            try {
                val session = vlm.createSession()
                try {
                    val inputData = mutableListOf<InputData>()
                    
                    image?.let {
                        // VLM은 너무 큰 이미지를 처리하지 못할 수 있으므로 리사이징 (보통 448x448 또는 512x512)
                        val targetSize = 448
                        val scaledBitmap = Bitmap.createScaledBitmap(it, targetSize, targetSize, true)
                        
                        // Bitmap을 ByteArray(JPEG)로 변환
                        val stream = ByteArrayOutputStream()
                        scaledBitmap.compress(Bitmap.CompressFormat.JPEG, 90, stream)
                        val byteArray = stream.toByteArray()
                        
                        inputData.add(InputData.Image(byteArray))
                        
                        // 사용 후 스케일링된 비트맵 메모리 해제
                        if (scaledBitmap != it) {
                            scaledBitmap.recycle()
                        }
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
