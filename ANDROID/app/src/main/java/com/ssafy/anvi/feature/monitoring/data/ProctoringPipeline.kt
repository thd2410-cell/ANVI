package com.ssafy.anvi.feature.monitoring.data

import android.graphics.Bitmap
import android.graphics.RectF
import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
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

    // 응시자×클래스 단위 단발성 보고 — 같은 className 의 후속 detection 은
    // VLM/Blur/sink 호출 자체를 스킵해 GPU/배터리/Mutex 점유 시간 모두 절약.
    // sink.send 성공 직후에만 등록 — 실패한 시도는 다음 detection 에서 재시도되어야 함.
    // 인스턴스(=시험 세션) 수명 동안만 유지. mutex 보호 하에서만 접근.
    private val reportedClasses = mutableSetOf<String>()

    /**
     * @param frame 부정 의심 시점의 카메라 프레임 (원본). 호출자가 회전 보정 후 전달 권장.
     * @param detection YOLO 감지 결과 1건
     * @param extraPersonBoxes 비식별화 시 클리어 유지할 extra_person bbox (정규화 좌표)
     * @return 처리된 evidence. 다른 처리 진행 중이면 null.
     */
    suspend fun process(
        frame: Bitmap,
        detection: DetectionResult,
        extraPersonBoxes: List<RectF> = emptyList(),
    ): ProctoringEvidence? = withContext(Dispatchers.Default) {
        if (!mutex.tryLock()) {
            _state.update { it.copy(skippedDueToBusy = it.skippedDueToBusy + 1) }
            Log.d(TAG, "skip — pipeline busy (skipped=${_state.value.skippedDueToBusy + 1})")
            return@withContext null
        }
        try {
            // 이미 서버로 보고된 className 이면 VLM/Blur/sink 모두 스킵.
            // CameraPreview 의 triggeredThreats 는 객체가 화면에서 사라지면 리셋되어
            // 같은 className 이 반복 트리거될 수 있는데, 그때마다 VLM 1~3초가 낭비됐었음.
            if (detection.className in reportedClasses) {
                _state.update {
                    it.copy(skippedAlreadyReported = it.skippedAlreadyReported + 1)
                }
                Log.d(TAG, "skip — already reported class=${detection.className}")
                return@withContext null
            }

            _state.update {
                it.copy(
                    stage = Stage.PROCESSING,
                    latestDetection = detection,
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
                val crashlytics = FirebaseCrashlytics.getInstance()
                crashlytics.log(
                    "ProctoringPipeline sink.send → class=${detection.className} " +
                        "judgement=${evidence.judgement?.category} confidence=${evidence.judgement?.confidence}"
                )
                val sinkResult = runCatching { sink.send(evidence) }
                sinkResult.onFailure { e ->
                    Log.e(TAG, "Sink failed", e)
                    crashlytics.log("ProctoringPipeline sink.send FAILED: ${e.message}")
                    crashlytics.recordException(e)
                }
                _state.update { current ->
                    if (sinkResult.isSuccess) {
                        // 성공한 className 만 dedup 집합에 등록 — 실패는 다음 detection 에서 재시도.
                        reportedClasses.add(detection.className)
                        crashlytics.setCustomKey(KEY_SINK_SUCCESS, current.sentCount + 1)
                        current.copy(
                            stage = Stage.IDLE,
                            sentCount = current.sentCount + 1,
                            lastSinkError = null,
                        )
                    } else {
                        val msg = sinkResult.exceptionOrNull()?.message.orEmpty()
                        crashlytics.setCustomKey(KEY_SINK_FAIL, current.failCount + 1)
                        current.copy(
                            stage = Stage.IDLE,
                            failCount = current.failCount + 1,
                            lastSinkError = msg,
                        )
                    }
                }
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
        // Crashlytics custom keys — 가장 마지막 누적값을 다음 비-치명/치명 보고서에 첨부.
        const val KEY_SINK_SUCCESS = "proctoring_sink_success"
        const val KEY_SINK_FAIL = "proctoring_sink_fail"
    }
}

/**
 * 디버그 오버레이가 보여줄 파이프라인 상태 스냅샷.
 */
data class ProctoringPipelineState(
    val stage: Stage = Stage.IDLE,
    val latestDetection: DetectionResult? = null,
    val vlmStatus: StepStatus = StepStatus.IDLE,
    val blurStatus: StepStatus = StepStatus.IDLE,
    val vlmLatencyMs: Long = 0,
    val blurLatencyMs: Long = 0,
    val lastEvidence: ProctoringEvidence? = null,
    val sentCount: Int = 0,
    val failCount: Int = 0,
    val lastSinkError: String? = null,
    val skippedDueToBusy: Int = 0,
    val skippedNotCheating: Int = 0,
    val skippedAlreadyReported: Int = 0,
)

enum class Stage { IDLE, PROCESSING, SENDING }
enum class StepStatus { IDLE, RUNNING, DONE }
