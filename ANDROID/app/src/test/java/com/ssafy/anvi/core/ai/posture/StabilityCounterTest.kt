package com.ssafy.anvi.core.ai.posture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * StabilityCounter 회귀 테스트.
 * 가상 시계로 시간을 진행시켜 3 초 누적 / 중간 리셋 / sticky unlock 동작을 검증.
 */
class StabilityCounterTest {

    private class FakeClock(var nowMs: Long = 0L) {
        fun advance(ms: Long) { nowMs += ms }
    }

    private fun newCounter(clock: FakeClock, holdMs: Long = 3000L) =
        StabilityCounter(clock = { clock.nowMs }, holdMs = holdMs)

    @Test
    fun `초기 상태 — progress 0, unlocked false`() {
        val clock = FakeClock()
        val counter = newCounter(clock)
        val s = counter.update(allPassed = false)
        assertEquals(0f, s.progress, 0f)
        assertFalse(s.unlocked)
    }

    @Test
    fun `정석 자세 3초 연속 유지 — progress 1_0 + unlocked true`() {
        val clock = FakeClock()
        val counter = newCounter(clock)

        counter.update(allPassed = true) // t=0 진입
        clock.advance(1500)
        val mid = counter.update(allPassed = true)
        assertEquals(0.5f, mid.progress, 0.001f)
        assertFalse(mid.unlocked)

        clock.advance(1500)
        val done = counter.update(allPassed = true)
        assertEquals(1.0f, done.progress, 0.001f)
        assertTrue(done.unlocked)
    }

    @Test
    fun `중간에 FAIL — progress 즉시 0 으로 리셋`() {
        val clock = FakeClock()
        val counter = newCounter(clock)

        counter.update(allPassed = true)
        clock.advance(2000)
        val before = counter.update(allPassed = true)
        assertTrue(before.progress > 0.6f)

        clock.advance(100)
        val after = counter.update(allPassed = false)
        assertEquals(0f, after.progress, 0f)
        assertFalse(after.unlocked)
    }

    @Test
    fun `리셋 후 재누적 — start 시점이 새 PASS 시점`() {
        val clock = FakeClock()
        val counter = newCounter(clock)

        counter.update(allPassed = true)
        clock.advance(2000)
        counter.update(allPassed = false) // 리셋

        clock.advance(500)
        counter.update(allPassed = true) // 새로 시작
        clock.advance(1500)
        val mid = counter.update(allPassed = true)
        assertEquals(0.5f, mid.progress, 0.001f) // 1500/3000
    }

    @Test
    fun `unlocked 는 sticky — 3초 도달 후 자세 흩뜨려도 unlocked 유지`() {
        val clock = FakeClock()
        val counter = newCounter(clock)

        counter.update(allPassed = true)
        clock.advance(3000)
        val unlocked = counter.update(allPassed = true)
        assertTrue(unlocked.unlocked)

        // 사용자가 검토하는 동안 자세가 흔들리는 시뮬레이션
        clock.advance(500)
        val wobble = counter.update(allPassed = false)
        assertEquals(0f, wobble.progress, 0f) // progress 는 리셋
        assertTrue("unlocked 는 유지되어야 함", wobble.unlocked) // sticky
    }

    @Test
    fun `progress 는 1_0 을 초과하지 않는다`() {
        val clock = FakeClock()
        val counter = newCounter(clock)

        counter.update(allPassed = true)
        clock.advance(10_000) // 10s 경과
        val s = counter.update(allPassed = true)
        assertEquals(1.0f, s.progress, 0f)
    }

    @Test
    fun `reset() — progress 와 unlocked 모두 초기화`() {
        val clock = FakeClock()
        val counter = newCounter(clock)

        counter.update(allPassed = true)
        clock.advance(3000)
        counter.update(allPassed = true)
        counter.reset()

        val s = counter.update(allPassed = true) // 새 누적 시작
        assertEquals(0f, s.progress, 0.001f)
        assertFalse(s.unlocked)
    }
}
