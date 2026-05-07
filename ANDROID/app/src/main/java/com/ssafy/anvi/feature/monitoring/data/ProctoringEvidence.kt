package com.ssafy.anvi.feature.monitoring.data

import org.json.JSONObject

/**
 * VLM 응답 JSON 을 proctor 화면 (`CandidateTimelineItem`) 호환 구조로 매핑한 결과.
 *
 * VLM 출력 계약은 [com.ssafy.anvi.core.ai.AnviQueryGenerator] 참고.
 * 파싱 실패 또는 누락 필드 발생 시 evidence 의 judgement 는 null.
 */
data class VlmJudgement(
    val category: String,        // "부정 행위" | "의심 행위" | "부정 아님"
    val title: String,           // 자유 텍스트 (예: "휴대폰 사용")
    val description: String,
    val confidence: Int,         // 0~100
    val confidenceLabel: String, // "VLM 확신" | "VLM 의심" | "부정 아님"
) {
    val isCheating: Boolean get() = category != CATEGORY_NOT_CHEATING

    companion object {
        const val CATEGORY_CHEATING = "부정 행위"
        const val CATEGORY_SUSPECT = "의심 행위"
        const val CATEGORY_NOT_CHEATING = "부정 아님"
    }
}

/**
 * 시험 중 부정행위 감지 1건에 대한 evidence — 백엔드 전송 직전 형태.
 *
 * **메모리**: blurredImageJpeg 는 압축된 JPG ByteArray (보통 50~200KB). RAM 보관.
 * **직렬화**: [toJson] 으로 JSON 문자열 생성. JPG 는 별도 파일로 저장하고 JSON 에 경로만 기록.
 *
 * @property timestamp evidence 생성 시각 (epoch ms)
 * @property detection YOLO 가 감지한 부정 객체 단일 건
 * @property gaze GazeDetector 가 산출한 응시자 시선 방향 텍스트 (디버그·메타데이터. 현재 VLM 프롬프트엔 미사용)
 * @property vlmRawResponse VLM 의 원문 응답 (디버깅·감사용 보존)
 * @property judgement vlmRawResponse 를 JSON 파싱한 구조화 결과. 파싱 실패 시 null.
 * @property blurredImageJpeg FaceBlurEngine 으로 비식별화된 프레임 (JPG q80)
 * @property vlmLatencyMs VLM 추론 소요 (ms)
 * @property blurLatencyMs FaceBlurEngine 처리 소요 (ms)
 */
data class ProctoringEvidence(
    val timestamp: Long,
    val detection: DetectionResult,
    val gaze: String,
    val vlmRawResponse: String,
    val judgement: VlmJudgement?,
    val blurredImageJpeg: ByteArray,
    val vlmLatencyMs: Long,
    val blurLatencyMs: Long,
) {
    /**
     * @param blurredImageRef JSON 안에 기록할 비식별화 이미지 파일 참조 (선택). null 이면 미기록.
     */
    fun toJson(blurredImageRef: String? = null): String {
        val detectionObj = JSONObject().apply {
            put("className", detection.className)
            put("classId", detection.classId)
            put("score", detection.score.toDouble())
            put("xmin", detection.xmin.toDouble())
            put("ymin", detection.ymin.toDouble())
            put("xmax", detection.xmax.toDouble())
            put("ymax", detection.ymax.toDouble())
        }
        val judgementObj = judgement?.let {
            JSONObject().apply {
                put("category", it.category)
                put("title", it.title)
                put("description", it.description)
                put("confidence", it.confidence)
                put("confidenceLabel", it.confidenceLabel)
            }
        }
        return JSONObject().apply {
            put("timestamp", timestamp)
            put("detection", detectionObj)
            put("gaze", gaze)
            put("vlmRawResponse", vlmRawResponse)
            put("judgement", judgementObj ?: JSONObject.NULL)
            put("vlmLatencyMs", vlmLatencyMs)
            put("blurLatencyMs", blurLatencyMs)
            if (blurredImageRef != null) put("blurredImagePath", blurredImageRef)
        }.toString(2)
    }

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is ProctoringEvidence) return false
        return timestamp == other.timestamp &&
            detection == other.detection &&
            gaze == other.gaze &&
            vlmRawResponse == other.vlmRawResponse &&
            judgement == other.judgement &&
            vlmLatencyMs == other.vlmLatencyMs &&
            blurLatencyMs == other.blurLatencyMs &&
            blurredImageJpeg.contentEquals(other.blurredImageJpeg)
    }

    override fun hashCode(): Int {
        var result = timestamp.hashCode()
        result = 31 * result + detection.hashCode()
        result = 31 * result + gaze.hashCode()
        result = 31 * result + vlmRawResponse.hashCode()
        result = 31 * result + (judgement?.hashCode() ?: 0)
        result = 31 * result + vlmLatencyMs.hashCode()
        result = 31 * result + blurLatencyMs.hashCode()
        result = 31 * result + blurredImageJpeg.contentHashCode()
        return result
    }
}
