package com.ssafy.anvi.feature.entry.data.dto

// 카메라 위치 점검 통과 결과만 서버에 저장한다.
// AI 3단계 판정이 모두 통과한 경우에만 완료 버튼이 활성되므로
// 호출 시점에 cameraPositionVerified 는 항상 true 가 전송된다.
data class CameraPrecheckRequest(
    val cameraPositionVerified: Boolean,
)
