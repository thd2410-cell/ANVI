package com.ssafy.anvi.feature.monitoring.data.remote

import com.ssafy.anvi.feature.monitoring.model.ExamSseEvent

/**
 * 시험 실시간 이벤트 구독 클라이언트 추상화.
 *
 * 기능 파트:
 * 1. connect/disconnect 책임을 UI 레이어에서 분리
 * 2. SSE 라이브러리 세부 구현을 숨기고 콜백 인터페이스만 노출
 * 3. 다음 단계에서 ExamWaiting / MainActivity 가 그대로 주입받아 사용할 수 있는 최소 단위 제공
 */
interface ExamSseClient {
    fun connect(
        accessToken: String,
        examId: Int,
        listener: Listener,
    )

    fun disconnect()

    interface Listener {
        fun onOpen()
        fun onEvent(event: ExamSseEvent)
        fun onError(throwable: Throwable)
        fun onClosed()
    }
}
