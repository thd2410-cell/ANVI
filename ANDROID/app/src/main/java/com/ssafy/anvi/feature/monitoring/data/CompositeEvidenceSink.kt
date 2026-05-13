package com.ssafy.anvi.feature.monitoring.data

import android.util.Log
import kotlinx.coroutines.async
import kotlinx.coroutines.supervisorScope

/**
 * 여러 [ProctoringEvidenceSink] 에 evidence 를 병렬 fan-out.
 *
 * `supervisorScope` 안에서 각 child 를 독립 launch 하므로 한 sink 가 throw 해도
 * 다른 sink 의 전송에는 영향이 없다. 모든 child 가 끝나야 `send` 가 반환되며,
 * 개별 실패는 Logcat 에만 남기고 외부로는 throw 하지 않는다 (호출자
 * `ProctoringPipeline` 입장에서는 1회 호출 = 항상 성공으로 보임).
 */
class CompositeEvidenceSink(
    private val sinks: List<ProctoringEvidenceSink>,
) : ProctoringEvidenceSink {

    constructor(vararg sinks: ProctoringEvidenceSink) : this(sinks.toList())

    override suspend fun send(evidence: ProctoringEvidence) {
        supervisorScope {
            sinks.map { sink ->
                async {
                    runCatching { sink.send(evidence) }
                        .onFailure { e ->
                            Log.e(TAG, "${sink::class.simpleName} failed", e)
                        }
                }
            }.forEach { it.await() }
        }
    }

    private companion object {
        const val TAG = "CompositeSink"
    }
}
