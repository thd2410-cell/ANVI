package com.ssafy.anvi.feature.monitoring.data

import org.json.JSONObject

/**
 * 시험 중 부정행위 감지 1건에 대한 evidence — 백엔드 전송 직전 형태.
 *
 * **메모리**: blurredImageJpeg 는 압축된 JPG ByteArray (보통 50~200KB). RAM 보관.
 * **직렬화**: [toJson] 으로 JSON 문자열 생성. JPG 는 별도 파일로 저장하고 JSON 에 경로만 기록.
 *
 * @property timestamp evidence 생성 시각 (epoch ms)
 * @property detection YOLO 가 감지한 부정 객체 단일 건
 * @property gaze GazeDetector 가 산출한 응시자 시선 방향 텍스트
 * @property vlmRawResponse VLM 의 원문 응답 (디버깅·감사용 보존)
 * @property vlmProbability VLM 응답에서 정규식 추출한 부정행위 확률 (0~100). 추출 실패 시 null.
 * @property blurredImageJpeg FaceBlurEngine 으로 비식별화된 프레임 (JPG q80)
 * @property vlmLatencyMs VLM 추론 소요 (ms)
 * @property blurLatencyMs FaceBlurEngine 처리 소요 (ms)
 */
data class ProctoringEvidence(
    val timestamp: Long,
    val detection: DetectionResult,
    val gaze: String,
    val vlmRawResponse: String,
    val vlmProbability: Int?,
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
        return JSONObject().apply {
            put("timestamp", timestamp)
            put("detection", detectionObj)
            put("gaze", gaze)
            put("vlmRawResponse", vlmRawResponse)
            put("vlmProbability", vlmProbability ?: JSONObject.NULL)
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
            vlmProbability == other.vlmProbability &&
            vlmLatencyMs == other.vlmLatencyMs &&
            blurLatencyMs == other.blurLatencyMs &&
            blurredImageJpeg.contentEquals(other.blurredImageJpeg)
    }

    override fun hashCode(): Int {
        var result = timestamp.hashCode()
        result = 31 * result + detection.hashCode()
        result = 31 * result + gaze.hashCode()
        result = 31 * result + vlmRawResponse.hashCode()
        result = 31 * result + (vlmProbability ?: 0)
        result = 31 * result + vlmLatencyMs.hashCode()
        result = 31 * result + blurLatencyMs.hashCode()
        result = 31 * result + blurredImageJpeg.contentHashCode()
        return result
    }
}
