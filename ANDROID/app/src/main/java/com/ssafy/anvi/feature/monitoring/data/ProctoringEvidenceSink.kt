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
 *
 * @param maxFiles 디렉토리에 보관할 evidence 짝(.json + .jpg) 최대 개수.
 *                 send 직후 초과분은 가장 오래된 timestamp 부터 짝으로 함께 삭제.
 *                 기본 100건 ≈ 폴더 ~20MB 상한.
 */
class LocalFileEvidenceSink(
    private val context: Context,
    private val maxFiles: Int = DEFAULT_MAX_FILES,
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
            enforceRetention(dir)
        }
    }

    // .json 기준으로 lastModified 내림차순 정렬 후 maxFiles 초과분 + 짝 jpg 삭제.
    // 짝이 깨진 (.jpg 만 남은) 경우는 다음 호출에서 정리.
    private fun enforceRetention(dir: File) {
        val jsons = dir.listFiles { f -> f.extension == "json" } ?: return
        if (jsons.size <= maxFiles) return
        jsons.sortedByDescending { it.lastModified() }
            .drop(maxFiles)
            .forEach { json ->
                val ts = json.nameWithoutExtension.removePrefix("evidence_")
                val jpg = File(dir, "evidence_${ts}.jpg")
                json.delete()
                if (jpg.exists()) jpg.delete()
            }
    }

    private companion object {
        const val DIR_NAME = "proctoring_evidence"
        const val TAG = "ProctoringSink"
        const val DEFAULT_MAX_FILES = 100
    }
}
