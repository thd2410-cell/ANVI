package com.ssafy.anvi.core.ai

import android.content.Context
import android.util.Log
import androidx.work.BackoffPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkInfo
import androidx.work.WorkManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.File
import java.util.concurrent.TimeUnit

/**
 * Gemma VLM 모델(약 2.5GB) 의 백그라운드 다운로드를 [WorkManager] 로 위임하는 싱글턴.
 *
 * **앱 종료 후에도 다운로드가 이어진다** — WorkManager 가 OS 단에서 작업을 보존하기 때문.
 * 네트워크 제약은 일부러 걸지 않아 셀룰러/Wi-Fi 모두에서 진행한다 (요구사항).
 *
 * 사용 흐름:
 * - [MainActivity.onCreate] 에서 [ensureDownloadStarted] 1회 호출 → unique work 등록.
 * - [ExamMainScreen] 등 모델을 필요로 하는 화면은 [state] 를 구독해 [State.READY] 가 되면
 *   [VlmInferenceEngine.initialize] 를 트리거.
 *
 * 동시성: [ensureDownloadStarted] 는 여러 번 호출되어도 안전 — WorkManager 의 unique work
 * 정책([ExistingWorkPolicy.KEEP]) 으로 중복 실행 방지.
 *
 * 디버그 빌드의 [MonitoringGate] 화면은 별도로 [ModelDownloader] 를 직접 호출하지만,
 * 운영 흐름과 동시 사용되지 않으므로 현재 구조 유지.
 */
object ModelPreloader {
    private const val TAG = "ModelPreloader"
    private const val MODEL_NAME = "gemma-4-E2B-it.litertlm"
    private const val MIN_VALID_SIZE = 2_000_000_000L
    private const val WORK_NAME = "anvi-vlm-model-download"

    enum class State { CHECKING, DOWNLOADING, READY, FAILED }

    private val _state = MutableStateFlow(State.CHECKING)
    val state: StateFlow<State> = _state.asStateFlow()

    // 0..100. WorkInfo.progress 가 비어있는 구간(ENQUEUED/SUCCEEDED 직후)은 마지막 값 유지 — UI 가 깜빡이지 않게.
    private val _progress = MutableStateFlow(0)
    val progress: StateFlow<Int> = _progress.asStateFlow()

    private val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    @Volatile
    private var observerStarted = false

    @Synchronized
    fun ensureDownloadStarted(context: Context) {
        val appContext = context.applicationContext

        // 이미 정상 크기로 존재하면 작업 큐 자체를 안 씀.
        if (modelFileReady(appContext)) {
            _state.value = State.READY
            _progress.value = 100
            Log.d(TAG, "model already present — skip enqueue")
            return
        }

        // backoff 30s ~ MAX (5h) 로 무기한 재시도.
        // 네트워크 제약 없음 — 셀룰러/Wi-Fi 모두 OK.
        val request = OneTimeWorkRequestBuilder<ModelDownloadWorker>()
            .setBackoffCriteria(BackoffPolicy.EXPONENTIAL, 30, TimeUnit.SECONDS)
            .build()

        WorkManager.getInstance(appContext).enqueueUniqueWork(
            WORK_NAME,
            ExistingWorkPolicy.KEEP,
            request,
        )
        Log.d(TAG, "enqueued unique work=$WORK_NAME")

        startObserverIfNeeded(appContext)
    }

    private fun startObserverIfNeeded(appContext: Context) {
        if (observerStarted) return
        observerStarted = true

        scope.launch {
            WorkManager.getInstance(appContext)
                .getWorkInfosForUniqueWorkFlow(WORK_NAME)
                .collect { infos ->
                    val info = infos.firstOrNull()
                    val newState = mapState(info, appContext)
                    if (_state.value != newState) {
                        Log.d(TAG, "state change: ${_state.value} → $newState (work=${info?.state})")
                        _state.value = newState
                    }
                    // 진행률은 RUNNING 일 때만 갱신. 완료 후 0 으로 리셋되는 것 방지.
                    val pct = info?.progress?.getInt(ModelDownloadWorker.KEY_PROGRESS, -1) ?: -1
                    if (pct in 0..100 && _progress.value != pct) {
                        _progress.value = pct
                    }
                    if (newState == State.READY && _progress.value != 100) {
                        _progress.value = 100
                    }
                }
        }
    }

    private fun mapState(info: WorkInfo?, appContext: Context): State {
        // 파일 검증이 유일한 신뢰 가능한 신호 — 정상 크기면 READY.
        // 과거에는 WorkInfo.SUCCEEDED 도 READY 로 매핑했지만, ModelDownloader 가 HTML 에러 페이지를
        // 정상 다운로드로 잘못 보고하던 케이스에서 파일이 깨져 있어도 READY 가 나와 오진 발생함.
        // 이제는 항상 파일 크기로만 READY 판정 (downloader 의 검증 강화와 짝).
        if (modelFileReady(appContext)) return State.READY

        return when (info?.state) {
            WorkInfo.State.RUNNING -> State.DOWNLOADING
            WorkInfo.State.ENQUEUED, WorkInfo.State.BLOCKED -> State.CHECKING
            WorkInfo.State.SUCCEEDED -> State.FAILED // 파일 검증 실패한 SUCCEEDED 는 사실상 실패
            WorkInfo.State.FAILED, WorkInfo.State.CANCELLED -> State.FAILED
            null -> State.CHECKING
        }
    }

    private fun modelFileReady(appContext: Context): Boolean {
        val file = File(appContext.filesDir, MODEL_NAME)
        return file.exists() && file.length() > MIN_VALID_SIZE
    }
}
