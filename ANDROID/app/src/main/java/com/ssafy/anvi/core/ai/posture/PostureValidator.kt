package com.ssafy.anvi.core.ai.posture

import com.ssafy.anvi.feature.monitoring.data.DetectionResult
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector

/**
 * YOLO 검출 결과를 받아 거치 자세가 정석 기준에 부합하는지 5 개 게이트로 판정한다.
 * (안정성 카운터는 Story 2 의 ViewModel 에서 처리 — 본 모듈은 단일 프레임 평가만 담당)
 *
 * ANVI 8 클래스 모델 기준:
 *   - examinee (3): 응시자 본인
 *   - extra_person (4): 다른 사람 (거부 사유)
 *   - laptop (5): 노트북
 */
class PostureValidator {

    enum class Gate {
        EXAMINEE_DETECTED,     // 응시자 1명만 검출, 다른 사람 0명
        EXAMINEE_HEIGHT,        // 상체 충분히 노출
        EXAMINEE_HEAD_VISIBLE,  // 머리 잘림 없음
        LAPTOP_DETECTED,        // 노트북 1개 이상
        LAPTOP_AREA,            // 노트북 화면 적절한 크기
    }

    enum class Reason {
        NO_EXAMINEE,            // 응시자 미검출
        EXTRA_PERSON,           // 다른 사람 동시 검출
        EXAMINEE_TOO_SMALL,     // 응시자가 너무 작음 (멀거나 잘림)
        EXAMINEE_TOO_LARGE,     // 응시자가 너무 큼 (가까움)
        EXAMINEE_HEAD_CUT,      // 머리가 화면 위쪽에서 잘림
        NO_LAPTOP,              // 노트북 미검출
        LAPTOP_TOO_SMALL,       // 노트북이 너무 작음
        LAPTOP_TOO_LARGE,       // 노트북이 너무 큼
    }

    data class Result(
        val passedGates: Set<Gate>,
        val failureReasons: List<Reason>,
        val examineeBbox: BBox? = null,
        val laptopBbox: BBox? = null,
    ) {
        val allPassed: Boolean get() = passedGates.size == Gate.values().size
        fun failed(gate: Gate): Boolean = gate !in passedGates
    }

    data class BBox(
        val xmin: Float,
        val ymin: Float,
        val xmax: Float,
        val ymax: Float,
    ) {
        val width: Float get() = (xmax - xmin).coerceAtLeast(0f)
        val height: Float get() = (ymax - ymin).coerceAtLeast(0f)
        val area: Float get() = width * height
    }

    fun validate(detections: List<DetectionResult>): Result {
        val passed = mutableSetOf<Gate>()
        val reasons = mutableListOf<Reason>()

        // 분류별 필터링 — ANVI 8 클래스 매핑 기준 (인덱스 + 이름 모두 매칭, 라벨 배열 변경 시 안전)
        val examinees = detections
            .filter { (it.classId == EXAMINEE_CLASS_ID || it.className == EXAMINEE_NAME) &&
                it.score >= PostureConfig.MIN_DETECTION_SCORE }
        val extraPersons = detections
            .filter { (it.classId == EXTRA_PERSON_CLASS_ID || it.className == EXTRA_PERSON_NAME) &&
                it.score >= PostureConfig.MIN_DETECTION_SCORE }
        val laptops = detections
            .filter { (it.classId == LAPTOP_CLASS_ID || it.className == LAPTOP_NAME) &&
                it.score >= PostureConfig.MIN_DETECTION_SCORE }

        // === Gate 1: 응시자 정확히 1명, 다른 사람 0명 ===
        val examinee: DetectionResult? = examinees.maxByOrNull { it.score }
        when {
            examinee == null -> reasons.add(Reason.NO_EXAMINEE)
            extraPersons.isNotEmpty() -> reasons.add(Reason.EXTRA_PERSON)
            else -> passed.add(Gate.EXAMINEE_DETECTED)
        }

        val examineeBbox = examinee?.toBBox()

        // === Gate 2: 상체 충분히 노출 (height 비율) ===
        if (examinee != null && examineeBbox != null) {
            val h = examineeBbox.height
            when {
                h < PostureConfig.EXAMINEE_HEIGHT_MIN -> reasons.add(Reason.EXAMINEE_TOO_SMALL)
                h > PostureConfig.EXAMINEE_HEIGHT_MAX -> reasons.add(Reason.EXAMINEE_TOO_LARGE)
                else -> passed.add(Gate.EXAMINEE_HEIGHT)
            }
        }

        // === Gate 3: 머리 안 잘림 (bbox.top 위치) ===
        if (examinee != null && examineeBbox != null) {
            if (examineeBbox.ymin < PostureConfig.EXAMINEE_TOP_MARGIN) {
                reasons.add(Reason.EXAMINEE_HEAD_CUT)
            } else {
                passed.add(Gate.EXAMINEE_HEAD_VISIBLE)
            }
        }

        // === Gate 4: 노트북 1개 이상 ===
        val laptop: DetectionResult? = laptops.maxByOrNull { it.score }
        if (laptop == null) {
            reasons.add(Reason.NO_LAPTOP)
        } else {
            passed.add(Gate.LAPTOP_DETECTED)
        }

        val laptopBbox = laptop?.toBBox()

        // === Gate 5: 노트북 화면 적절한 크기 ===
        if (laptop != null && laptopBbox != null) {
            val area = laptopBbox.area
            when {
                area < PostureConfig.LAPTOP_AREA_MIN -> reasons.add(Reason.LAPTOP_TOO_SMALL)
                area > PostureConfig.LAPTOP_AREA_MAX -> reasons.add(Reason.LAPTOP_TOO_LARGE)
                else -> passed.add(Gate.LAPTOP_AREA)
            }
        }

        return Result(
            passedGates = passed,
            failureReasons = reasons,
            examineeBbox = examineeBbox,
            laptopBbox = laptopBbox,
        )
    }

    private fun DetectionResult.toBBox() = BBox(xmin, ymin, xmax, ymax)

    companion object {
        // ANVI 부정행위 탐지 모델(yolo26n_int8.tflite, 8 클래스)을 사용한다.
        // 라벨 examinee / extra_person / laptop 모두 멘토 제공 모델에 포함되어 있어 별도 검출기 도입 없이 그대로 활용 가능.
        // ObjectDetector.ANVI_CLASSES 가 변경(추가/재정렬)될 가능성에 대비해 인덱스 + 이름을 둘 다 매칭한다.
        // (공개 COCO YOLO 로 폴백할 경우 person/laptop 만 있고 extra_person 분류가 사라지므로 인원수 카운트 기반 검사로 전환해야 함.)
        private const val EXAMINEE_CLASS_ID = 3
        private const val EXTRA_PERSON_CLASS_ID = 4
        private const val LAPTOP_CLASS_ID = 5
        private const val EXAMINEE_NAME = "examinee"
        private const val EXTRA_PERSON_NAME = "extra_person"
        private const val LAPTOP_NAME = "laptop"
    }
}
