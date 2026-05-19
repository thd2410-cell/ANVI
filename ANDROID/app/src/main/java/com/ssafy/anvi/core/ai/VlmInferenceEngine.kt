package com.ssafy.anvi.core.ai

import android.content.Context
import android.graphics.Bitmap
import android.util.Log
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Content
import com.google.ai.edge.litertlm.Contents
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.firebase.crashlytics.FirebaseCrashlytics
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

    // generateResponse 의 native sendMessage 와 close 가 동시에 실행되지 못하게 직렬화.
    // ObjectDetector 핫픽스(#S14P31S301-425)와 같은 종류의 use-after-close 방지 — 화면 종료 직후
    // 진행 중이던 추론이 native engine destroy 와 겹치면 silent SIGSEGV 발생.
    private val inferenceLock = Any()

    val isReady: Boolean get() = engine != null

    /**
     * 모델 초기화 — visionBackend GPU 우선 시도 후 실패 시 CPU 로 fallback.
     *
     * S22 Ultra 등에서 Adreno GPU driver / LiteRT-LM op 호환성 이슈로 GPU 초기화가 실패한
     * 사례가 발생함 (#S14P31S301-470 관련). GPU 가 안 되더라도 CPU 로라도 VLM 을 살려서
     * 감독 파이프라인 자체가 죽지 않게 보호. CPU vision 은 2~5배 느리지만 호환성 100%.
     *
     * text backend 는 이미 CPU 라 fallback 대상 아님.
     */
    suspend fun initialize() {
        if (engine != null) return // 이미 초기화되었다면 중복 로드 방지

        withContext(Dispatchers.IO) {
            val crashlytics = FirebaseCrashlytics.getInstance()
            val modelName = "gemma-4-E2B-it.litertlm"

            // 우선순위:
            //   1. filesDir (정상 다운로드 경로 — 최초 1회 ModelDownloader 가 채움)
            //   2. /data/local/tmp (개발용 fallback — 앱 uninstall/재설치 사이클에 보존됨)
            //      adb push gemma-4-E2B-it.litertlm /data/local/tmp/ 한 번만 해두면
            //      재빌드로 filesDir 가 wipe 되어도 다운로드 재실행 없이 즉시 사용 가능
            val internalFile = File(context.filesDir, modelName)
            val tmpFile = File("/data/local/tmp", modelName)
            val modelFile = when {
                internalFile.exists() -> internalFile
                tmpFile.exists() && tmpFile.canRead() -> {
                    Log.e(TAG, "filesDir 에 모델 없음 — /data/local/tmp 에서 직접 사용 (개발 fallback)")
                    tmpFile
                }
                else -> {
                    Log.e(TAG, "에러: 모델 파일이 존재하지 않습니다. (filesDir/${modelName} 또는 /data/local/tmp/${modelName})")
                    crashlytics.log("VLM init aborted — model file missing")
                    crashlytics.setCustomKey(KEY_VLM_READY, false)
                    return@withContext
                }
            }

            crashlytics.log("VLM init started — path=${modelFile.absolutePath} size=${modelFile.length()}")
            Log.e(TAG, "Gemma VLM 초기화 시도... 경로: ${modelFile.absolutePath}")
            Log.e(TAG, "모델 파일 발견. 크기: ${modelFile.length()} bytes. 로딩 시작...")

            // GPU 우선, 실패 시 CPU. 텍스트 디코더는 항상 CPU.
            val visionBackends = listOf("GPU" to Backend.GPU(), "CPU" to Backend.CPU())
            for ((idx, pair) in visionBackends.withIndex()) {
                val (label, visionBackend) = pair
                val attemptStart = System.currentTimeMillis()
                try {
                    // visionBackend 가 EngineConfig 에 명시되어야 이미지 입력 처리 가능.
                    // backend (텍스트 디코더) 와 별도 필드 — 누락 시 이미지 input 에서 SIGSEGV.
                    val config = EngineConfig(
                        modelPath = modelFile.absolutePath,
                        backend = Backend.CPU(),
                        visionBackend = visionBackend,
                        cacheDir = context.cacheDir.absolutePath,
                    )
                    val engineInstance = Engine(config)
                    engineInstance.initialize()

                    synchronized(inferenceLock) {
                        engine = engineInstance
                    }
                    val elapsed = System.currentTimeMillis() - attemptStart
                    Log.e(TAG, "Gemma VLM 초기화 완료! (vision=$label, attempt=${idx + 1}, ${elapsed}ms)")
                    crashlytics.log("VLM init complete (vision=$label, attempt=${idx + 1}, ${elapsed}ms)")
                    crashlytics.setCustomKey(KEY_VLM_READY, true)
                    crashlytics.setCustomKey(KEY_VLM_INIT_LATENCY_MS, elapsed)
                    crashlytics.setCustomKey(KEY_VLM_VISION_BACKEND, label)
                    return@withContext
                } catch (e: Exception) {
                    val elapsed = System.currentTimeMillis() - attemptStart
                    Log.e(TAG, "VLM init attempt ${idx + 1} 실패 (vision=$label, ${elapsed}ms): ${e.message}", e)
                    crashlytics.log("VLM init attempt ${idx + 1} FAILED (vision=$label, ${elapsed}ms): ${e.message}")
                    crashlytics.recordException(e)
                    // 다음 visionBackend 로 fallback. CPU 도 실패하면 루프 끝나고 vlm_ready=false 로 종료.
                }
            }

            crashlytics.log("VLM init exhausted — all visionBackends failed")
            crashlytics.setCustomKey(KEY_VLM_READY, false)
        }
    }

    /**
     * VLM 모델에 텍스트 프롬프트와 이미지를 함께 전달하여 결과를 받아옵니다.
     *
     * SDK v0.11+ Conversation API 사용 — 이미지 preprocess 가 자동으로 처리됨.
     * 매 호출마다 단발성 conversation 을 만들고 닫음 (대화 컨텍스트 유지 안 함).
     *
     * 동시성: native sendMessage 와 [close] 는 [inferenceLock] 으로 직렬화 — close 가 진행 중이면
     * 추론은 즉시 "Error: 엔진 초기화 안됨" 으로 반환되고 use-after-close native crash 회피.
     */
    suspend fun generateResponse(prompt: String, image: Bitmap? = null): String {
        return withContext(Dispatchers.IO) {
            val crashlytics = FirebaseCrashlytics.getInstance()
            crashlytics.log("VLM inference start — image=${image != null} promptLen=${prompt.length}")
            Log.d(TAG, "VLM 추론 요청 (이미지: ${image != null})")
            val start = System.currentTimeMillis()
            try {
                synchronized(inferenceLock) {
                    val vlm = engine
                        ?: return@synchronized "Error: 엔진 초기화 안됨. 모델 로딩 중이거나 파일이 없습니다."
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
                        val elapsed = System.currentTimeMillis() - start
                        Log.d(TAG, "VLM 응답 완료 (${elapsed}ms): \n$result")
                        crashlytics.log("VLM inference done (${elapsed}ms, len=${result.length})")
                        result
                    }
                }
            } catch (e: Exception) {
                Log.e(TAG, "VLM 에러: ${e.message}")
                crashlytics.log("VLM inference FAILED: ${e.message}")
                crashlytics.recordException(e)
                "Error: ${e.message}"
            }
        }
    }

    fun close() {
        // 진행 중인 native sendMessage 가 끝나기를 기다린 뒤 close — 동시 destroy 방지.
        synchronized(inferenceLock) {
            FirebaseCrashlytics.getInstance().log("VLM close called")
            engine?.close()
            engine = null
        }
    }

    private companion object {
        const val KEY_VLM_READY = "vlm_ready"
        const val KEY_VLM_INIT_LATENCY_MS = "vlm_init_latency_ms"
        const val KEY_VLM_VISION_BACKEND = "vlm_vision_backend"
    }
}
