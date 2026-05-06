package com.ssafy.anvi.core.ai.posture

/**
 * 거치 자세가 정석 기준에 부합한 상태로 [holdMs] ms 연속 유지됐는지 추적한다.
 *
 * Story 2 — "안정성 카운터":
 *  - 모든 게이트가 PASS 인 상태가 [holdMs] 연속 유지되면 [Snapshot.unlocked] 가 true 로 전환된다.
 *  - 한 프레임이라도 FAIL 이면 [Snapshot.progress] 는 즉시 0 으로 리셋된다.
 *  - 한번 unlocked = true 가 되면 sticky — "사용자 검토 시간 확보" UX 를 위해
 *    이후 자세가 흔들려도 unlocked 는 유지된다 (progress 는 리셋되지만).
 *
 * 시간 출처는 [clock] 으로 주입한다 (테스트는 가상 시계, 프로덕션은 SystemClock.elapsedRealtime).
 */
class StabilityCounter(
    private val clock: () -> Long,
    private val holdMs: Long = DEFAULT_HOLD_MS,
) {

    private var startMs: Long? = null
    private var unlocked: Boolean = false

    /**
     * 매 프레임 호출. 직전 프레임의 게이트 종합 결과 [allPassed] 를 받아 진행도를 갱신한다.
     *
     * @return 갱신된 진행도 + 잠금 해제 여부.
     */
    fun update(allPassed: Boolean): Snapshot {
        val now = clock()
        val progress = if (allPassed) {
            val start = startMs ?: now.also { startMs = it }
            ((now - start).toFloat() / holdMs.toFloat()).coerceIn(0f, 1f)
        } else {
            startMs = null
            0f
        }
        if (progress >= 1f) unlocked = true
        return Snapshot(progress = progress, unlocked = unlocked)
    }

    /** 화면 재진입 등 세션 시작 시 호출. unlocked 까지 초기화한다. */
    fun reset() {
        startMs = null
        unlocked = false
    }

    data class Snapshot(
        /** 0.0 ~ 1.0 정규화 진행도. holdMs 도달 시 1.0. */
        val progress: Float,
        /** 한번이라도 progress 가 1.0 에 도달했는지. sticky. */
        val unlocked: Boolean,
    )

    companion object {
        const val DEFAULT_HOLD_MS: Long = 3000L
    }
}
