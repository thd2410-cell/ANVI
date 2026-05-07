package com.ssafy.anvi.feature.monitoring.data

import android.graphics.Bitmap
import android.graphics.RectF
import android.util.Log
import com.ssafy.anvi.core.ai.AnviQueryGenerator
import com.ssafy.anvi.core.ai.FaceBlurEngine
import com.ssafy.anvi.core.ai.VlmInferenceEngine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.ByteArrayOutputStream

/**
 * 시험 진행 중 부정 객체 감지 1건을 받아 백그라운드 파이프라인을 실행한다:
 * 1. AnviQueryGenerator 로 동적 프롬프트 생성
 * 2. (병렬) VLM 추론 — 원본 frame + 프롬프트 → 부정행위 판단 응답
 * 3. (병렬) FaceBlurEngine — 응시자 머리 비식별화
 * 4. 결과를 [ProctoringEvidence] 로 조합 → [ProctoringEvidenceSink] 호출
 *
 * **동시성 가드**: VLM 1회 추론이 1~3초 걸리므로 한 번에 1건만 처리.
 * 진행 중 새 요청 도착 시 [process] 가 null 반환 + skipped 카운터 증가.
 *
 * **상태 관찰**: 디버그 오버레이가 [state] StateFlow 를 구독해 단계별 진행을 표시.
 */
class ProctoringPipeline(
    private val vlmEngine: VlmInferenceEngine,
    private val queryGenerator: AnviQueryGenerator,
    private val blurEngine: FaceBlurEngine,
    private val sink: ProctoringEvidenceSink,
) {
    private val mutex = Mutex()
    private val _state = MutableStateFlow(ProctoringPipelineState())
    val state: StateFlow<ProctoringPipelineState> = _state.asStateFlow()

    /**
     * @param frame 부정 의심 시점의 카메라 프레임 (원본). 호출자가 회전 보정 후 전달 권장.
     * @param detection YOLO 감지 결과 1건
     * @param gazeDirection 시선 텍스트 (evidence 메타·디버그 표시용. 현재 VLM 프롬프트엔 미사용)
     * @param extraPersonBoxes 비식별화 시 클리어 유지할 extra_person bbox (정규화 좌표)
     * @return 처리된 evidence. 다른 처리 진행 중이면 null.
     */
    suspend fun process(
        frame: Bitmap,
        detection: DetectionResult,
        gazeDirection: String,
        extraPersonBoxes: List<RectF> = emptyList(),
    ): ProctoringEvidence? = withContext(Dispatchers.Default) {
        if (!mutex.tryLock()) {
            _state.update { it.copy(skippedDueToBusy = it.skippedDueToBusy + 1) }
            Log.d(TAG, "skip — pipeline busy (skipped=${_state.value.skippedDueToBusy + 1})")
            return@withContext null
        }
        try {
            _state.update {
                it.copy(
                    stage = Stage.PROCESSING,
                    latestDetection = detection,
                    latestGaze = gazeDirection,
                    vlmStatus = StepStatus.RUNNING,
                    blurStatus = StepStatus.RUNNING,
                    vlmLatencyMs = 0,
                    blurLatencyMs = 0,
                )
            }

            val centerX = (detection.xmin + detection.xmax) / 2f
            val centerY = (detection.ymin + detection.ymax) / 2f
            val prompt = queryGenerator.generate(
                objectName = detection.className,
                x = centerX,
                y = centerY,
            )

            // VLM 과 Blur 를 병렬 실행 — 둘은 서로 독립
            val evidence = coroutineScope {
                val vlmDeferred = async {
                    val start = System.currentTimeMillis()
                    val response = runCatching { vlmEngine.generateResponse(prompt, frame) }
                        .getOrElse { e ->
                            Log.e(TAG, "VLM failed", e)
                            "ERROR: ${e.message}"
                        }
                    val elapsed = System.currentTimeMillis() - start
                    _state.update { it.copy(vlmStatus = StepStatus.DONE, vlmLatencyMs = elapsed) }
                    response to elapsed
                }
                val blurDeferred = async {
                    val start = System.currentTimeMillis()
                    val blurred = runCatching { blurEngine.blurFaces(frame, extraPersonBoxes) }
                        .getOrElse { e ->
                            Log.e(TAG, "Blur failed", e)
                            frame
                        }
                    val elapsed = System.currentTimeMillis() - start
                    _state.update { it.copy(blurStatus = StepStatus.DONE, blurLatencyMs = elapsed) }
                    blurred to elapsed
                }

                val (vlmResponse, vlmMs) = vlmDeferred.await()
                val (blurredBitmap, blurMs) = blurDeferred.await()

                val jpeg = ByteArrayOutputStream().use { out ->
                    blurredBitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
                    out.toByteArray()
                }
                if (blurredBitmap !== frame) blurredBitmap.recycle()

                ProctoringEvidence(
                    timestamp = System.currentTimeMillis(),
                    detection = detection,
                    gaze = gazeDirection,
                    vlmRawResponse = vlmResponse,
                    judgement = parseJudgement(vlmResponse),
                    blurredImageJpeg = jpeg,
                    vlmLatencyMs = vlmMs,
                    blurLatencyMs = blurMs,
                )
            }

            _state.update { it.copy(stage = Stage.SENDING, lastEvidence = evidence) }
            // "부정 아님" 판정은 감독관에게 보낼 evidence 가 아님 → sink 스킵
            val shouldSend = evidence.judgement?.isCheating ?: true
            if (shouldSend) {
                runCatching { sink.send(evidence) }
                    .onFailure { e -> Log.e(TAG, "Sink failed", e) }
                _state.update { it.copy(stage = Stage.IDLE, sentCount = it.sentCount + 1) }
            } else {
                Log.d(TAG, "skip sink — judgement=부정 아님 (confidence=${evidence.judgement.confidence})")
                _state.update { it.copy(stage = Stage.IDLE, skippedNotCheating = it.skippedNotCheating + 1) }
            }
            evidence
        } finally {
            mutex.unlock()
        }
    }

    /**
     * VLM 원문에서 첫 번째 JSON 객체 블록을 찾아 [VlmJudgement] 로 매핑.
     * 코드펜스(```json ... ```) 가 섞여 있어도 첫 `{` ~ 마지막 `}` 구간을 시도.
     * 필수 필드 누락이나 타입 불일치 시 null 반환.
     */
    private fun parseJudgement(response: String): VlmJudgement? {
        val start = response.indexOf('{')
        val end = response.lastIndexOf('}')
        if (start < 0 || end <= start) return null
        return runCatching {
            val obj = JSONObject(response.substring(start, end + 1))
            VlmJudgement(
                category = obj.getString("category"),
                title = obj.getString("title"),
                description = obj.getString("description"),
                confidence = obj.getInt("confidence").coerceIn(0, 100),
                confidenceLabel = obj.getString("confidenceLabel"),
            )
        }.onFailure { Log.w(TAG, "VLM JSON parse failed: ${it.message}") }.getOrNull()
    }

    private companion object {
        const val TAG = "ProctoringPipeline"
        const val JPEG_QUALITY = 80
    }
}

/**
 * 디버그 오버레이가 보여줄 파이프라인 상태 스냅샷.
 */
data class ProctoringPipelineState(
    val stage: Stage = Stage.IDLE,
    val latestDetection: DetectionResult? = null,
    val latestGaze: String = "",
    val vlmStatus: StepStatus = StepStatus.IDLE,
    val blurStatus: StepStatus = StepStatus.IDLE,
    val vlmLatencyMs: Long = 0,
    val blurLatencyMs: Long = 0,
    val lastEvidence: ProctoringEvidence? = null,
    val sentCount: Int = 0,
    val skippedDueToBusy: Int = 0,
    val skippedNotCheating: Int = 0,
)

enum class Stage { IDLE, PROCESSING, SENDING }
enum class StepStatus { IDLE, RUNNING, DONE }
