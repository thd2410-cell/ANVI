package com.ssafy.anvi.feature.monitoring.data.dto

// POST /api/v1/app/detection-logs 의 ApiResponse<data> 본문.
// imageS3Key 는 multipart 에 image 가 없거나 S3 업로드 실패 시 null.
data class DetectionLogResponseDto(
    val logId: Int,
    val createdAt: String,
    val imageS3Key: String?,
)
