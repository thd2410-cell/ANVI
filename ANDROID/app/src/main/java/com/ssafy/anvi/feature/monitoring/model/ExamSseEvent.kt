package com.ssafy.anvi.feature.monitoring.model

/**
 * SSE 시험 이벤트 모델.
 *
 * 기능 파트:
 * 1. 서버가 보내는 event name 을 프론트에서 안전하게 분기하기 위한 타입 정의
 * 2. CONNECTED 는 현재 시험 상태를 함께 전달하므로 payload 전용 모델 분리
 * 3. 시작/종료/취소 이벤트는 examId 만 알면 되므로 단순 이벤트로 통일
 */
sealed interface ExamSseEvent {
    data class Connected(
        val examId: Int,
        val examStatus: String,
    ) : ExamSseEvent

    data class ExamStarted(
        val examId: Int,
    ) : ExamSseEvent

    data class ExamCompleted(
        val examId: Int,
    ) : ExamSseEvent

    data class ExamCancelled(
        val examId: Int,
    ) : ExamSseEvent
}
