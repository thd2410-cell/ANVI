package com.ssafy.anvi.core.ai.posture

import com.ssafy.anvi.feature.monitoring.data.DetectionResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * PostureValidator AC 회귀 테스트.
 * 좌표는 [0, 1] 정규화된 화면 좌표 기준. score 는 PostureConfig.MIN_DETECTION_SCORE 이상으로 설정.
 */
class PostureValidatorTest {

    private val validator = PostureValidator()

    private fun examinee(
        xmin: Float = 0.2f, ymin: Float = 0.1f, xmax: Float = 0.8f, ymax: Float = 0.9f,
        score: Float = 0.9f,
    ) = DetectionResult(xmin, ymin, xmax, ymax, score, classId = 3, className = "examinee")

    // extra_person 은 모델에서 제거되어 examinee 로 병합됨 — 동일 클래스로 두 번째 사람 검출.
    private fun secondExaminee(score: Float = 0.9f) =
        DetectionResult(0.0f, 0.0f, 0.2f, 0.4f, score, classId = 3, className = "examinee")

    private fun laptop(
        xmin: Float = 0.3f, ymin: Float = 0.6f, xmax: Float = 0.7f, ymax: Float = 0.9f,
        score: Float = 0.9f,
    ) = DetectionResult(xmin, ymin, xmax, ymax, score, classId = 4, className = "laptop")

    @Test
    fun `정석 자세 — 모든 게이트 PASS`() {
        val result = validator.validate(listOf(examinee(), laptop()))
        assertTrue("expected all gates passed: ${result.failureReasons}", result.allPassed)
        assertTrue(result.failureReasons.isEmpty())
    }

    @Test
    fun `사람 0명 — NO_EXAMINEE 사유와 함께 사람 게이트 FAIL`() {
        val result = validator.validate(listOf(laptop()))
        assertTrue(result.failed(PostureValidator.Gate.EXAMINEE_DETECTED))
        assertTrue(PostureValidator.Reason.NO_EXAMINEE in result.failureReasons)
    }

    @Test
    fun `사람 2명 (examinee 2개 검출) — EXTRA_PERSON 사유로 FAIL`() {
        val result = validator.validate(listOf(examinee(), secondExaminee(), laptop()))
        assertTrue(result.failed(PostureValidator.Gate.EXAMINEE_DETECTED))
        assertTrue(PostureValidator.Reason.EXTRA_PERSON in result.failureReasons)
    }

    @Test
    fun `응시자가 너무 작음 — bbox 높이가 0_5 미만이면 FAIL`() {
        // height = 0.4 (< 0.50)
        val small = examinee(ymin = 0.3f, ymax = 0.7f)
        val result = validator.validate(listOf(small, laptop()))
        assertTrue(result.failed(PostureValidator.Gate.EXAMINEE_HEIGHT))
        assertTrue(PostureValidator.Reason.EXAMINEE_TOO_SMALL in result.failureReasons)
    }

    @Test
    fun `응시자 머리 잘림 — bbox top 이 0_05 미만이면 FAIL`() {
        // ymin = 0.02 (< 0.05) → 머리 잘림
        val cropped = examinee(ymin = 0.02f, ymax = 0.95f)
        val result = validator.validate(listOf(cropped, laptop()))
        assertTrue(result.failed(PostureValidator.Gate.EXAMINEE_HEAD_VISIBLE))
        assertTrue(PostureValidator.Reason.EXAMINEE_HEAD_CUT in result.failureReasons)
    }

    @Test
    fun `노트북 미검출 — NO_LAPTOP 사유로 FAIL`() {
        val result = validator.validate(listOf(examinee()))
        assertTrue(result.failed(PostureValidator.Gate.LAPTOP_DETECTED))
        assertTrue(result.failed(PostureValidator.Gate.LAPTOP_AREA))
        assertTrue(PostureValidator.Reason.NO_LAPTOP in result.failureReasons)
    }

    @Test
    fun `노트북이 너무 작음 — 면적이 0_05 미만이면 FAIL`() {
        // 0.1 x 0.1 = 0.01 (< 0.05)
        val tiny = laptop(xmin = 0.4f, ymin = 0.7f, xmax = 0.5f, ymax = 0.8f)
        val result = validator.validate(listOf(examinee(), tiny))
        assertTrue(result.failed(PostureValidator.Gate.LAPTOP_AREA))
        assertTrue(PostureValidator.Reason.LAPTOP_TOO_SMALL in result.failureReasons)
    }

    @Test
    fun `노트북이 너무 큼 — 면적이 0_4 초과이면 FAIL`() {
        // 0.8 x 0.7 = 0.56 (> 0.40)
        val huge = laptop(xmin = 0.1f, ymin = 0.2f, xmax = 0.9f, ymax = 0.9f)
        val result = validator.validate(listOf(examinee(), huge))
        assertTrue(result.failed(PostureValidator.Gate.LAPTOP_AREA))
        assertTrue(PostureValidator.Reason.LAPTOP_TOO_LARGE in result.failureReasons)
    }

    @Test
    fun `MIN_DETECTION_SCORE 미만 검출은 무시된다`() {
        val weak = examinee(score = PostureConfig.MIN_DETECTION_SCORE - 0.05f)
        val result = validator.validate(listOf(weak, laptop()))
        assertTrue(PostureValidator.Reason.NO_EXAMINEE in result.failureReasons)
        assertFalse(result.allPassed)
    }

    @Test
    fun `Result allPassed 는 5 개 게이트 모두 통과 시에만 true`() {
        val result = validator.validate(listOf(examinee(), laptop()))
        assertEquals(PostureValidator.Gate.values().size, result.passedGates.size)
        assertTrue(result.allPassed)
    }
}
