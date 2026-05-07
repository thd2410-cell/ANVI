package com.ssafy.anvi.core.ai

/**
 * YOLO 감지 결과 + 카메라 프레임 → VLM 입력 프롬프트.
 *
 * **출력 계약 (proctor 화면 호환)**: VLM 응답은 아래 5필드 JSON 1개만이어야 한다.
 * 파서가 그대로 [com.ssafy.anvi.feature.monitoring.data.VlmJudgement] 로 매핑한다.
 * ```
 * {
 *   "category": "부정 행위" | "의심 행위" | "부정 아님",
 *   "title": "짧은 제목 (15자 이내, 자유 텍스트)",
 *   "description": "응시자 행동을 1~2문장으로 설명",
 *   "confidence": 0~100,
 *   "confidenceLabel": "VLM 확신" | "VLM 의심" | "부정 아님"
 * }
 * ```
 *
 * 시선 이탈은 옆모습 위주의 카메라 각도 특성상 보류. 부정 객체 감지 트리거만 처리.
 */
class AnviQueryGenerator {

    /** YOLO x, y (0~1) → 사람 표현 ("우측 하단" 등) */
    fun getPositionName(x: Float, y: Float): String {
        val horizontal = if (x < 0.33f) "좌측" else if (x < 0.66f) "중앙" else "우측"
        val vertical = if (y < 0.33f) "상단" else if (y < 0.66f) "중간" else "하단"
        return "$horizontal $vertical"
    }

    // YOLO 클래스명(영/스네이크) → 한글. 미지정 클래스는 원문 유지.
    private fun translateObj(obj: String): String = when (obj.lowercase().replace(' ', '_')) {
        "cell_phone" -> "휴대폰"
        "book" -> "책"
        "laptop" -> "노트북"
        "earphone" -> "이어폰"
        "smartwatch" -> "스마트워치"
        "mask" -> "마스크"
        "extra_person" -> "다른 사람"
        "examinee" -> "응시자"
        else -> obj
    }

    /**
     * @param objectName YOLO 클래스명 (영문 원문)
     * @param x 객체 중심 x (0~1)
     * @param y 객체 중심 y (0~1)
     */
    fun generate(objectName: String, x: Float, y: Float): String {
        val position = getPositionName(x, y)
        val translated = translateObj(objectName)

        // Gemma-IT 프롬프트 템플릿. JSON 1개만 출력하도록 스키마와 예시를 명시.
        return "<start_of_turn>user\n" + """
            너는 무감독 시험의 부정행위 판독 보조 AI다.
            이 시험은 모든 전자기기·책·종이가 금지된 폐쇄형(closed-book) 시험이다.

            카메라 프레임에서 YOLO 가 [$translated] 을(를) [$position] 영역에서 검출했다.
            첨부 이미지를 직접 보고 응시자의 실제 사용 여부를 판단해라.

            아래 JSON 1개만 출력해라. 다른 설명·마크다운·코드펜스 절대 금지.

            {
              "category": "<부정 행위 | 의심 행위 | 부정 아님>",
              "title": "<짧은 제목 15자 이내>",
              "description": "<응시자 행동 1~2문장 한국어>",
              "confidence": <0~100 정수>,
              "confidenceLabel": "<VLM 확신 | VLM 의심 | 부정 아님>"
            }

            판정 규칙:
            - 응시자가 해당 물체를 손에 들거나 시선·자세로 명백히 사용 중이면
              category="부정 행위", confidence>=80, confidenceLabel="VLM 확신".
            - 사용 의심되나 가려짐·각도 등으로 단정 곤란하면
              category="의심 행위", 50<=confidence<80, confidenceLabel="VLM 의심".
            - 물체가 화면에만 있고 응시자가 사용하지 않거나 책상 위에 단순 방치된 상태면
              category="부정 아님", confidence<50, confidenceLabel="부정 아님".

            예시:
            {"category":"부정 행위","title":"휴대폰 사용","description":"응시자가 우측 책상에서 휴대폰을 들어 화면을 응시하고 있음.","confidence":92,"confidenceLabel":"VLM 확신"}
        """.trimIndent() + "\n<end_of_turn>\n<start_of_turn>model\n"
    }
}
