package com.ssafy.anvi.feature.entry.data.dto

// 360도 환경 촬영 후 클라이언트(YOLO 12장 분석)가 통과 판정한 결과만 서버에 저장한다.
// 위반 검출 시에는 재촬영을 강제하므로 항상 environmentVerified = true 가 전송된다.
data class EnvironmentPrecheckRequest(
    val environmentVerified: Boolean,
)
