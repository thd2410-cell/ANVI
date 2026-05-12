package com.ssafy.anvi.feature.entry.data.dto

// 사전 점검 단ㄴ계 저장 API 들이 공통으로 반환하는 결과 모델
data class PrecheckStepResultResponse(
    val precheckId: Int,
    val deviceId: Int,
    val batteryOptimizationOff: Boolean?,
    val identityVerified: Boolean?,
    val environmentVerified: Boolean?,
    val cameraPositionVerified: Boolean?,
    val allPassed: Boolean,
    val modifiedAt: String,
)
