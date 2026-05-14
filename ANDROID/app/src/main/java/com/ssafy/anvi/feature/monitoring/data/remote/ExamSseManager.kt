package com.ssafy.anvi.feature.monitoring.data.remote

import android.util.Log
import com.ssafy.anvi.feature.monitoring.model.ExamSseConnectionState
import com.ssafy.anvi.feature.monitoring.model.ExamSseEvent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * 시험 SSE 연결 수명주기와 재연결 정책을 관리하는 manager.
 *
 * 기능 힌트:
 * 1. onClosed/onError 이후 3초 내 재연결을 책임진다.
 * 2. 화면 이탈로 인한 정상 disconnect 와 네트워크 끊김을 구분한다.
 * 3. stale callback 을 무시해 중복 재연결과 상태 꼬임을 줄인다.
 */
class ExamSseManager(
    private val client: ExamSseClient = OkHttpExamSseClient(),
    private val reconnectDelayMs: Long = 3_000L,
) {
    companion object {
        private const val TAG = "ExamSseManager"
    }

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var currentAccessToken: String? = null
    private var currentExamId: Int? = null
    private var reconnectJob: Job? = null
    private var listener: Listener? = null
    private var manuallyDisconnected: Boolean = true
    private var connectionState: ExamSseConnectionState = ExamSseConnectionState.Disconnected
    private var connectionSequence: Long = 0L

    fun start(
        accessToken: String,
        examId: Int,
        listener: Listener,
    ) {
        val sameSession =
            currentAccessToken == accessToken &&
                currentExamId == examId

        this.listener = listener
        manuallyDisconnected = false

        Log.d(
            TAG,
            "start examId=$examId state=$connectionState sameSession=$sameSession reconnectActive=${reconnectJob?.isActive == true}",
        )

        // Waiting -> Main 전환처럼 같은 시험 세션이면 기존 연결을 유지한다.
        if (sameSession && connectionState != ExamSseConnectionState.Disconnected) {
            Log.d(TAG, "reuse existing connection examId=$examId state=$connectionState")
            notifyState(connectionState)
            return
        }

        reconnectJob?.cancel()
        reconnectJob = null
        currentAccessToken = accessToken
        currentExamId = examId
        connectNow()
    }

    fun stop() {
        Log.d(TAG, "stop examId=$currentExamId state=$connectionState")
        manuallyDisconnected = true
        reconnectJob?.cancel()
        reconnectJob = null
        client.disconnect()
        currentAccessToken = null
        currentExamId = null
        listener = null
        connectionState = ExamSseConnectionState.Disconnected
    }

    private fun connectNow() {
        val accessToken = currentAccessToken ?: return
        val examId = currentExamId ?: return
        val sequence = ++connectionSequence

        connectionState =
            if (connectionState == ExamSseConnectionState.Reconnecting) {
                ExamSseConnectionState.Reconnecting
            } else {
                ExamSseConnectionState.Connecting
            }

        Log.d(TAG, "connectNow seq=$sequence examId=$examId state=$connectionState")
        notifyState(connectionState)

        client.connect(
            accessToken = accessToken,
            examId = examId,
            listener = object : ExamSseClient.Listener {
                override fun onOpen() {
                    if (sequence != connectionSequence) {
                        Log.d(TAG, "ignore stale onOpen seq=$sequence current=$connectionSequence")
                        return
                    }
                    reconnectJob?.cancel()
                    reconnectJob = null
                    connectionState = ExamSseConnectionState.Connected
                    Log.d(TAG, "onOpen seq=$sequence examId=$examId")
                    notifyState(connectionState)
                    listener?.onOpen()
                }

                override fun onEvent(event: ExamSseEvent) {
                    if (sequence != connectionSequence) {
                        Log.d(TAG, "ignore stale onEvent seq=$sequence current=$connectionSequence event=$event")
                        return
                    }
                    Log.d(TAG, "onEvent seq=$sequence examId=$examId event=${event.javaClass.simpleName}")
                    listener?.onEvent(event)
                }

                override fun onError(throwable: Throwable) {
                    if (sequence != connectionSequence) {
                        Log.d(TAG, "ignore stale onError seq=$sequence current=$connectionSequence")
                        return
                    }
                    Log.w(TAG, "onError seq=$sequence examId=$examId message=${throwable.message}", throwable)
                    listener?.onError(throwable)
                    scheduleReconnect()
                }

                override fun onClosed() {
                    if (sequence != connectionSequence) {
                        Log.d(TAG, "ignore stale onClosed seq=$sequence current=$connectionSequence")
                        return
                    }
                    Log.d(TAG, "onClosed seq=$sequence examId=$examId")
                    listener?.onClosed()
                    scheduleReconnect()
                }
            },
        )
    }

    private fun scheduleReconnect() {
        if (manuallyDisconnected) {
            Log.d(TAG, "skip reconnect manually disconnected")
            return
        }
        if (currentAccessToken.isNullOrBlank() || (currentExamId ?: -1) <= 0) {
            Log.d(TAG, "skip reconnect missing session examId=$currentExamId")
            return
        }
        if (reconnectJob?.isActive == true) {
            Log.d(TAG, "skip reconnect already scheduled examId=$currentExamId")
            return
        }

        connectionState = ExamSseConnectionState.Reconnecting
        Log.d(TAG, "scheduleReconnect examId=$currentExamId delayMs=$reconnectDelayMs")
        notifyState(connectionState)

        reconnectJob = scope.launch {
            try {
                delay(reconnectDelayMs)
                if (manuallyDisconnected) {
                    Log.d(TAG, "cancel reconnect after delay due to manual disconnect")
                    return@launch
                }
                connectNow()
            } catch (_: CancellationException) {
                Log.d(TAG, "reconnect job cancelled examId=$currentExamId")
            }
        }
    }

    private fun notifyState(state: ExamSseConnectionState) {
        listener?.onConnectionStateChanged(state)
    }

    interface Listener {
        fun onOpen()
        fun onEvent(event: ExamSseEvent)
        fun onError(throwable: Throwable)
        fun onClosed()
        fun onConnectionStateChanged(state: ExamSseConnectionState)
    }
}
