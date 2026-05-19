package com.ssafy.anvi.feature.monitoring.data

import android.util.Log
import com.google.firebase.crashlytics.FirebaseCrashlytics
import com.google.gson.Gson
import com.ssafy.anvi.feature.monitoring.data.dto.DetectionLogRequestDto
import com.ssafy.anvi.feature.monitoring.data.remote.DetectionLogApi
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody
import okhttp3.RequestBody.Companion.toRequestBody
import java.io.IOException
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * Spring 앱 서버의 `POST /api/v1/app/detection-logs` 로 evidence 1건을 multipart 업로드.
 *
 * 인증: 생성 시 받은 [accessToken] 을 매 요청 `Authorization: Bearer ...` 헤더로 전달.
 * 실패: HTTP 4xx/5xx, 네트워크 오류 모두 [IOException] 으로 throw — `ProctoringPipeline`
 * 의 `runCatching` 가 잡아서 다음 감지 처리에 영향 주지 않음.
 *
 * @param accessToken JWT — PIN 로그인 응답에서 [ExamEntrySessionStore] 로 저장된 값.
 * @param examineeId  서버 측 응시자 ID — 같은 로그인 응답에서 받은 값.
 */
class HttpEvidenceSink(
    private val api: DetectionLogApi,
    private val accessToken: String,
    private val examineeId: Int,
    private val gson: Gson = Gson(),
) : ProctoringEvidenceSink {

    override suspend fun send(evidence: ProctoringEvidence) {
        val crashlytics = FirebaseCrashlytics.getInstance()
        val dto = evidence.toDto(examineeId)
        val dataPart = gson.toJson(dto).toRequestBody(JSON_MEDIA_TYPE)
        val imagePart = evidence.blurredImageJpeg.toImagePart()

        crashlytics.log("HttpEvidenceSink → POST detection-logs (examineeId=$examineeId, type=${dto.detectionType})")

        val response = api.submit(
            authorization = "Bearer $accessToken",
            data = dataPart,
            image = imagePart,
        )

        if (!response.isSuccessful) {
            val errBody = response.errorBody()?.string().orEmpty()
            crashlytics.log("HttpEvidenceSink ← HTTP ${response.code()} ${response.message()} — $errBody")
            throw IOException(
                "detection-log HTTP ${response.code()} ${response.message()} — $errBody"
            )
        }
        val body = response.body()
        if (body == null || !body.success) {
            crashlytics.log("HttpEvidenceSink ← API failure code=${body?.code} message=${body?.message}")
            throw IOException(
                "detection-log API failure — code=${body?.code} message=${body?.message}"
            )
        }
        val data = body.data
        crashlytics.log("HttpEvidenceSink ← OK logId=${data?.logId} imageS3Key=${data?.imageS3Key}")
        Log.d(
            TAG,
            "posted detection-log → logId=${data?.logId} imageS3Key=${data?.imageS3Key}",
        )
    }

    private fun ProctoringEvidence.toDto(examineeId: Int): DetectionLogRequestDto {
        // VLM 판정과 무관하게 sink 까지 도달함 — 여기서 종류만 분류.
        // VLM 이 "부정 아님" 으로 본 케이스도 SUSPICIOUS 로 올려 감독관이 직접 확인할 수 있게.
        val type = when {
            judgement == null -> TYPE_SUSPICIOUS                                  // 파싱 실패
            !judgement.isCheating -> TYPE_SUSPICIOUS                              // VLM "부정 아님" — 감독관 검토 필요
            judgement.confidence >= CHEATING_CONFIDENCE_THRESHOLD -> TYPE_CHEATING // 강한 부정 판정
            else -> TYPE_SUSPICIOUS                                                // 약한 부정 판정
        }
        val rawInference = mapOf(
            "className" to detection.className,
            "classId" to detection.classId,
            "score" to detection.score,
            "xmin" to detection.xmin,
            "ymin" to detection.ymin,
            "xmax" to detection.xmax,
            "ymax" to detection.ymax,
        )
        return DetectionLogRequestDto(
            examineeId = examineeId,
            detectedAt = Instant.ofEpochMilli(timestamp)
                .atZone(ZoneId.systemDefault())
                .toLocalDateTime()
                .format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
            detectionType = type,
            rawInference = rawInference,
            vlmResult = vlmRawResponse,
            vlmScenario = null,
            confidence = judgement?.confidence?.toDouble()?.div(100.0),
        )
    }

    private fun ByteArray.toImagePart(): MultipartBody.Part {
        val body = toRequestBody(JPEG_MEDIA_TYPE, 0, size)
        return MultipartBody.Part.createFormData(
            name = "image",
            filename = "evidence.jpg",
            body = body,
        )
    }

    private companion object {
        const val TAG = "HttpEvidenceSink"
        const val TYPE_CHEATING = "CHEATING"
        const val TYPE_SUSPICIOUS = "SUSPICIOUS"
        const val CHEATING_CONFIDENCE_THRESHOLD = 80
        val JSON_MEDIA_TYPE = "application/json".toMediaType()
        val JPEG_MEDIA_TYPE = "image/jpeg".toMediaType()
    }
}
