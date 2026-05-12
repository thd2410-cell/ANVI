package com.ssafy.anvi.core.ai

/**
 * YOLO 감지 결과 + 카메라 프레임 → VLM 입력 프롬프트.
 *
 * **정책**: 무감독 온라인 코딩 시험. 부정 물체는 단순 소지·존재만으로도 위반.
 * VLM 의 역할은 "사용 중인지" 판단이 아니라 **YOLO 탐지가 진짜 그 물체인지(오탐 검증)** 다.
 * → confidence>=80: YOLO 탐지가 명확히 진짜
 * → 50~79: 비슷한 다른 물체일 가능성 있음
 * → <50: YOLO 오탐, 다른 물체로 보임 (sink 스킵)
 *
 * **출력 계약 (proctor 화면 호환)**: 5필드 JSON 1개. 파서는 [com.ssafy.anvi.feature.monitoring.data.VlmJudgement].
 * ```
 * {
 *   "category": "부정 행위" | "의심 행위" | "부정 아님",
 *   "title": "<짧은 제목 15자 이내>",
 *   "description": "<응시자 행동 1~2문장 한국어>",
 *   "confidence": 0~100,
 *   "confidenceLabel": "VLM 확신" | "VLM 의심" | "부정 아님"
 * }
 * ```
 */
class AnviQueryGenerator {

    /** YOLO x, y (0~1) → 사람 표현 ("우측 하단" 등) */
    fun getPositionName(x: Float, y: Float): String {
        val horizontal = if (x < 0.33f) "좌측" else if (x < 0.66f) "중앙" else "우측"
        val vertical = if (y < 0.33f) "상단" else if (y < 0.66f) "중간" else "하단"
        return "$horizontal $vertical"
    }

    // YOLO 클래스명(영/스네이크) → 한글 표시명. 미지정은 원문.
    private fun translateObj(obj: String): String = when (normalize(obj)) {
        "cell_phone" -> "휴대폰"
        "book" -> "책"
        "earphone" -> "이어폰"
        "smartwatch" -> "스마트워치"
        "mask" -> "마스크"
        "extra_person" -> "다른 사람"
        "examinee" -> "응시자"
        "laptop" -> "노트북"
        else -> obj
    }

    private fun normalize(obj: String): String = obj.lowercase().replace(' ', '_')

    /**
     * 클래스별 검증 가이드 — VLM 이 이 단서를 보고 진짜인지 오탐인지 판정.
     * (true positive 단서 / false positive 혼동 대상)
     */
    private fun verificationHint(obj: String): String = when (normalize(obj)) {
        "cell_phone" -> """
            진짜 단서: 매끈한 직사각형 디스플레이, 얇은 두께, 화면 켜진 흔적, 손가락 터치 자세.
            혼동 가능: 리모컨, 카드지갑, 작은 노트, 코딩 테스트 카드, 명함.
        """.trimIndent()

        "book" -> """
            진짜 단서: 두꺼운 종이 묶음, 펼친 페이지, 표지 디자인, 제본 자국.
            혼동 가능: 단순 종이 한 장, 노트북 받침대, 키보드 위 카드, 박스 포장.
        """.trimIndent()

        "earphone" -> """
            진짜 단서: 귀에 꽂힌 형태, Y자 케이블, 무선 이어폰의 흰색 둥근 모양, 케이스.
            혼동 가능: 머리카락, 안경다리, USB 케이블, 작은 액세서리, 귀걸이.
            ※ earphone 은 작은 객체라 false positive 가 빈번함 — 명확하지 않으면 보수적으로 의심/부정 아님 판정.
        """.trimIndent()

        "smartwatch" -> """
            진짜 단서: 손목 위 사각/원형 디스플레이, 켜진 화면, 시계 줄.
            혼동 가능: 일반 아날로그 시계, 팔찌, 손목 밴드, 헬스케어 트래커(밴드형).
        """.trimIndent()

        "mask" -> """
            진짜 단서: 얼굴 하단(코·입) 을 덮은 천/부직포, 양쪽 귀걸이 줄.
            혼동 가능: 손으로 입 가림, 옷깃, 목도리, 수염.
            ※ 신원 위장 우려로 마스크 착용은 금지 정책.
        """.trimIndent()

        "extra_person" -> """
            진짜 단서: 응시자와 명확히 구분되는 두 번째 얼굴/몸, 다른 옷·머리.
            혼동 가능: 거울 반사, 액자·포스터 속 인물, 모니터 화면 속 영상, 응시자 본인의 그림자.
            ※ 진짜 다른 사람으로 확인되면 즉시 "부정 행위" + confidence>=90 판정.
        """.trimIndent()

        else -> "혼동되기 쉬운 다른 물체와 신중히 비교해라."
    }

    /**
     * @param objectName YOLO 클래스명 (영문 원문)
     * @param x 객체 중심 x (0~1)
     * @param y 객체 중심 y (0~1)
     */
    fun generate(objectName: String, x: Float, y: Float): String {
        val position = getPositionName(x, y)
        val translated = translateObj(objectName)
        val hint = verificationHint(objectName)

        // Gemma-IT 프롬프트 템플릿. JSON 1개만 출력하도록 스키마와 예시를 명시.
        return "<start_of_turn>user\n" + """
            너는 무감독 온라인 코딩 시험의 부정행위 판독 보조 AI 다.
            정책: 부정 물체는 **단순 소지·존재만으로도 위반**이다. 사용 중인지는 판단하지 마라.
            너의 역할은 **YOLO 가 [$translated] 로 탐지한 객체가 진짜 그 물체인지 검증**하는 것이다.

            카메라 프레임에서 YOLO 가 [$translated] 을(를) [$position] 영역에서 검출했다.
            첨부 이미지를 직접 보고 진짜 [$translated] 가 맞는지, 아니면 비슷한 다른 물체로 오탐했는지 판정해라.

            $hint

            아래 JSON 1개만 출력해라. 다른 설명·마크다운·코드펜스 절대 금지.

            {
              "category": "<부정 행위 | 의심 행위 | 부정 아님>",
              "title": "<짧은 제목 15자 이내>",
              "description": "<무엇이 보이고 왜 그렇게 판정했는지 1~2문장 한국어>",
              "confidence": <0~100 정수>,
              "confidenceLabel": "<VLM 확신 | VLM 의심 | 부정 아님>"
            }

            판정 규칙:
            - 진짜 [$translated] 가 명확히 보임 → category="부정 행위", confidence>=80, confidenceLabel="VLM 확신".
            - [$translated] 일 가능성은 있으나 다른 물체와 혼동될 여지가 있음 → category="의심 행위", 50<=confidence<80, confidenceLabel="VLM 의심".
            - YOLO 오탐으로 보임 (다른 물체이거나 식별 불가) → category="부정 아님", confidence<50, confidenceLabel="부정 아님".

            예시:
            {"category":"부정 행위","title":"휴대폰 소지","description":"응시자 우측 책상 위에 화면이 켜진 직사각형 휴대폰이 명확히 보임.","confidence":92,"confidenceLabel":"VLM 확신"}
        """.trimIndent() + "\n<end_of_turn>\n<start_of_turn>model\n"
    }
}
