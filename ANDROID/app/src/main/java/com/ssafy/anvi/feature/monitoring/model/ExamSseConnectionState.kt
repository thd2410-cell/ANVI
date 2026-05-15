package com.ssafy.anvi.feature.monitoring.model

/**
 * 시험 SSE 연결 상태.
 *
 * 기능 힌트:
 * 1. 연결/재연결 흐름을 화면 로직과 분리해서 추적하기 위한 최소 상태 모델
 * 2. onClosed/onError 이후 3초 재연결 스케줄 여부를 구분하기 위해 Reconnecting 상태를 둔다
 * 3. 필요 시 추후 디버그 UI나 로그 노출에도 그대로 재사용할 수 있다
 */
enum class ExamSseConnectionState {
    Disconnected,
    Connecting,
    Connected,
    Reconnecting,
}
