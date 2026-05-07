package com.ssafy.anvi.feature.monitoring.data

import android.content.Context
import android.util.Log
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * ProctoringPipeline 이 evidence 1건을 외부로 내보내는 통로.
 *
 * 현재 구현체: [LocalFileEvidenceSink] — 단말 내부 저장소에 JSON+JPG 덤프.
 * 향후 백엔드 API 가 정의되면 HttpEvidenceSink 로 교체 (pipeline 코드 변경 없음).
 */
interface ProctoringEvidenceSink {
    suspend fun send(evidence: ProctoringEvidence)
}

/**
 * `context.filesDir/proctoring_evidence/` 에 evidence 1건당 두 파일을 저장:
 * - `evidence_{timestamp}.json` — 메타데이터
 * - `evidence_{timestamp}.jpg`  — 비식별화된 이미지
 *
 * adb 로 끌어와 디버깅:
 * ```
 * adb pull /data/data/com.ssafy.anvi/files/proctoring_evidence/ ./dump/
 * ```
 */
class LocalFileEvidenceSink(
    private val context: Context,
) : ProctoringEvidenceSink {

    override suspend fun send(evidence: ProctoringEvidence) {
        withContext(Dispatchers.IO) {
            val dir = File(context.filesDir, DIR_NAME).apply { mkdirs() }
            val ts = evidence.timestamp
            val imgFile = File(dir, "evidence_${ts}.jpg")
            val jsonFile = File(dir, "evidence_${ts}.json")
            imgFile.writeBytes(evidence.blurredImageJpeg)
            jsonFile.writeText(evidence.toJson(blurredImageRef = imgFile.name))
            Log.d(
                TAG,
                "saved evidence_$ts (${evidence.detection.className}, " +
                    "judgement=${evidence.judgement?.category ?: "?"}/${evidence.judgement?.confidence ?: "?"}%) " +
                    "→ ${jsonFile.absolutePath} + ${imgFile.length() / 1024}KB jpg",
            )
        }
    }

    private companion object {
        const val DIR_NAME = "proctoring_evidence"
        const val TAG = "ProctoringSink"
    }
}
