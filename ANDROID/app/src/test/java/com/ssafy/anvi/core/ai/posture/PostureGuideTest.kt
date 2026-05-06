package com.ssafy.anvi.core.ai.posture

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * PostureGuide 우선순위 매핑 회귀 테스트.
 *
 * Story 3 — 매 프레임 정확히 1 개의 가이드 멘트가 우선순위에 따라 결정되어야 한다.
 */
class PostureGuideTest {

    private val allGates = PostureValidator.Gate.values().toSet()

    /** Result 생성 헬퍼. failureReasons 만 의미를 가짐. */
    private fun result(
        passedGates: Set<PostureValidator.Gate> = emptySet(),
        failureReasons: List<PostureValidator.Reason> = emptyList(),
    ) = PostureValidator.Result(passedGates = passedGates, failureReasons = failureReasons)

    @Test
    fun `모든 게이트 PASS — HoldSteady 안내`() {
        val r = result(passedGates = allGates)
        assertEquals(PostureGuide.Message.HoldSteady, PostureGuide.pick(r))
    }

    @Test
    fun `사람 미검출 — SitDown`() {
        val r = result(failureReasons = listOf(PostureValidator.Reason.NO_EXAMINEE))
        assertEquals(PostureGuide.Message.SitDown, PostureGuide.pick(r))
    }

    @Test
    fun `다른 사람 동시 검출 — HideOthers`() {
        val r = result(failureReasons = listOf(PostureValidator.Reason.EXTRA_PERSON))
        assertEquals(PostureGuide.Message.HideOthers, PostureGuide.pick(r))
    }

    @Test
    fun `응시자 너무 작음 — MoveCloserToExaminee`() {
        val r = result(failureReasons = listOf(PostureValidator.Reason.EXAMINEE_TOO_SMALL))
        assertEquals(PostureGuide.Message.MoveCloserToExaminee, PostureGuide.pick(r))
    }

    @Test
    fun `머리 잘림 — TiltDownForHead`() {
        val r = result(failureReasons = listOf(PostureValidator.Reason.EXAMINEE_HEAD_CUT))
        assertEquals(PostureGuide.Message.TiltDownForHead, PostureGuide.pick(r))
    }

    @Test
    fun `노트북 미검출 — AdjustAngleForLaptop`() {
        val r = result(failureReasons = listOf(PostureValidator.Reason.NO_LAPTOP))
        assertEquals(PostureGuide.Message.AdjustAngleForLaptop, PostureGuide.pick(r))
    }

    @Test
    fun `노트북 너무 작음 — MoveCloserToLaptop`() {
        val r = result(failureReasons = listOf(PostureValidator.Reason.LAPTOP_TOO_SMALL))
        assertEquals(PostureGuide.Message.MoveCloserToLaptop, PostureGuide.pick(r))
    }

    @Test
    fun `노트북 너무 큼 — MoveAwayFromLaptop`() {
        val r = result(failureReasons = listOf(PostureValidator.Reason.LAPTOP_TOO_LARGE))
        assertEquals(PostureGuide.Message.MoveAwayFromLaptop, PostureGuide.pick(r))
    }

    @Test
    fun `사람 미검출 + 노트북 미검출 — 응시자 우선 (SitDown)`() {
        val r = result(
            failureReasons = listOf(
                PostureValidator.Reason.NO_LAPTOP,
                PostureValidator.Reason.NO_EXAMINEE,
            ),
        )
        assertEquals(PostureGuide.Message.SitDown, PostureGuide.pick(r))
    }

    @Test
    fun `머리 잘림 + 노트북 미검출 — 응시자 우선 (TiltDownForHead)`() {
        val r = result(
            failureReasons = listOf(
                PostureValidator.Reason.EXAMINEE_HEAD_CUT,
                PostureValidator.Reason.NO_LAPTOP,
            ),
        )
        assertEquals(PostureGuide.Message.TiltDownForHead, PostureGuide.pick(r))
    }

    @Test
    fun `응시자 작음 + 머리 잘림 — 거리 조정이 머리 각도보다 우선`() {
        val r = result(
            failureReasons = listOf(
                PostureValidator.Reason.EXAMINEE_HEAD_CUT,
                PostureValidator.Reason.EXAMINEE_TOO_SMALL,
            ),
        )
        assertEquals(PostureGuide.Message.MoveCloserToExaminee, PostureGuide.pick(r))
    }

    @Test
    fun `다른 사람 + 응시자 작음 — 다른 사람 분리가 우선`() {
        val r = result(
            failureReasons = listOf(
                PostureValidator.Reason.EXAMINEE_TOO_SMALL,
                PostureValidator.Reason.EXTRA_PERSON,
            ),
        )
        assertEquals(PostureGuide.Message.HideOthers, PostureGuide.pick(r))
    }
}
