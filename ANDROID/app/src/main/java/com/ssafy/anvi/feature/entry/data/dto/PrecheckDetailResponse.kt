package com.ssafy.anvi.feature.entry.data.dto

// 사전점검 4단계 완료 여부를 한 번에 복구 판단할 때 사용하는 GET 응답 모델.
data class PrecheckDetailResponse(
    val precheckId: Int,
    val deviceId: Int,
    val batteryOptimizationOff: Boolean?,
    val identityVerified: Boolean?,
    val environmentVerified: Boolean?,
    val cameraPositionVerified: Boolean?,
    val allPassed: Boolean,
)
