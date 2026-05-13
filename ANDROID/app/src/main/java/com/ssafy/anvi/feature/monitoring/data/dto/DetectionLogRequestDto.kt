package com.ssafy.anvi.feature.monitoring.data.dto

// POST /api/v1/app/detection-logs 의 multipart `data` part 본문.
// 서버 스펙: examineeId/detectedAt/detectionType/rawInference 필수, 나머지 선택.
// vlmScenario 는 백엔드 코드 체계 확정 전까지 null 송신 (Gson 이 null 필드는 직렬화에서 제외).
data class DetectionLogRequestDto(
    val examineeId: Int,
    val detectedAt: String,
    val detectionType: String,
    val rawInference: Map<String, Any>,
    val vlmResult: String? = null,
    val vlmScenario: String? = null,
    val confidence: Double? = null,
)
