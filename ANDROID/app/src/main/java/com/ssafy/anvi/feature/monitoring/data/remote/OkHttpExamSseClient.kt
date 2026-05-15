package com.ssafy.anvi.feature.monitoring.data.remote

import com.ssafy.anvi.core.network.NetworkClient
import com.ssafy.anvi.core.network.NetworkConfig
import com.ssafy.anvi.feature.monitoring.model.ExamSseEvent
import okhttp3.Request
import okhttp3.Response
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import org.json.JSONObject

/**
 * OkHttp SSE 구현체.
 *
 * - SSE 전용 OkHttpClient(readTimeout=0, pingInterval) 사용으로 idle 끊김 방지.
 * - 재연결/오류 정책은 상위 `ExamSseManager` 가 담당한다.
 */
class OkHttpExamSseClient : ExamSseClient {
    private val eventSourceFactory by lazy {
        EventSources.createFactory(NetworkClient.sseOkHttpClient)
    }
    private var eventSource: EventSource? = null

    override fun connect(
        accessToken: String,
        examId: Int,
        listener: ExamSseClient.Listener,
    ) {
        disconnect()

        val request = Request.Builder()
            .url("${NetworkConfig.BASE_URL}api/v1/app/exam/$examId/events")
            .addHeader("Authorization", "Bearer $accessToken")
            .build()

        eventSource = eventSourceFactory.newEventSource(
            request,
            object : EventSourceListener() {
                override fun onOpen(eventSource: EventSource, response: Response) {
                    listener.onOpen()
                }

                override fun onEvent(
                    eventSource: EventSource,
                    id: String?,
                    type: String?,
                    data: String,
                ) {
                    val event = parseEvent(type = type, data = data) ?: return
                    listener.onEvent(event)
                }

                override fun onClosed(eventSource: EventSource) {
                    listener.onClosed()
                }

                override fun onFailure(
                    eventSource: EventSource,
                    t: Throwable?,
                    response: Response?,
                ) {
                    listener.onError(
                        t ?: IllegalStateException("시험 SSE 연결이 비정상 종료되었습니다.")
                    )
                }
            }
        )
    }

    override fun disconnect() {
        eventSource?.cancel()
        eventSource = null
    }

    /**
     * 서버 SSE payload 파싱.
     *
     * 1. CONNECTED 는 examStatus 를 같이 읽는다
     * 2. 시작/종료/취소 이벤트는 examId 만 추출한다
     * 3. 모르는 이벤트는 무시해서 상위 레이어 분기를 단순화한다
     */
    private fun parseEvent(type: String?, data: String): ExamSseEvent? {
        val json = JSONObject(data)

        return when (type) {
            "CONNECTED" -> ExamSseEvent.Connected(
                examId = json.getInt("examId"),
                examStatus = json.optString("examStatus", "UNKNOWN"),
            )

            "EXAM_STARTED" -> ExamSseEvent.ExamStarted(
                examId = json.getInt("examId"),
            )

            "EXAM_COMPLETED" -> ExamSseEvent.ExamCompleted(
                examId = json.getInt("examId"),
            )

            "EXAM_CANCELLED" -> ExamSseEvent.ExamCancelled(
                examId = json.getInt("examId"),
            )

            else -> null
        }
    }
}
