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
 *   "category": "부정 행위" | "의심 행위" | "주의 관찰",
 *   "title": "<짧은 제목 15자 이내>",
 *   "description": "<응시자 행동 1~2문장 한국어>",
 *   "confidence": 0~100,
 *   "confidenceLabel": "VLM 확신" | "VLM 의심" | "주의 관찰"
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
    // examinee_absent / extra_person 은 모델 출력이 아니라 CameraPreview 가 examinee count 로
    // 합성한 synthetic 클래스명이다 (extra_person 은 모델에서 examinee 로 병합됨).
    private fun translateObj(obj: String): String = when (normalize(obj)) {
        "cell_phone" -> "휴대폰"
        "book" -> "책"
        "earphone" -> "이어폰"
        "smartwatch" -> "스마트워치"
        "mask" -> "마스크"
        "extra_person" -> "다른 사람"
        "examinee" -> "응시자"
        "examinee_absent" -> "응시자 자리 이탈"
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
            ※ earphone 은 작은 객체라 false positive 가 빈번함 — 명확하지 않으면 보수적으로 의심/주의 관찰 판정.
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

        else -> "혼동되기 쉬운 다른 물체와 신중히 비교해라."
    }

    /**
     * @param objectName YOLO 클래스명 (영문 원문). synthetic 값 examinee_absent / extra_person 도 허용.
     * @param x 객체 중심 x (0~1) — synthetic 케이스는 의미 없음
     * @param y 객체 중심 y (0~1) — synthetic 케이스는 의미 없음
     *
     * 반환값은 raw user message — LiteRT-LM 의 conversation.sendMessage() 가 내부적으로
     * <start_of_turn>user ... <end_of_turn><start_of_turn>model chat template 을 자동 적용한다.
     * 호출 측에서 수동으로 마커를 박으면 이중 wrapping 되어 모델 입력이 망가지므로 절대 금지.
     */
    fun generate(objectName: String, x: Float, y: Float): String = when (normalize(objectName)) {
        "examinee_absent" -> absentBody()
        "extra_person" -> extraPersonBody()
        else -> objectBody(objectName, x, y)
    }

    private fun objectBody(objectName: String, x: Float, y: Float): String {
        val position = getPositionName(x, y)
        val translated = translateObj(objectName)
        val hint = verificationHint(objectName)

        return """
            역할: 무감독 온라인 코딩 시험의 부정행위 판독 AI.
            정책: 휴대폰·책·이어폰·스마트워치·마스크는 단순 소지·존재만으로도 부정 행위. 사용 중인지는 판단하지 마라.

            기본 원칙: YOLO 가 이미 [$translated] 로 1차 탐지했으므로 기본 신뢰한다.
            너의 역할은 YOLO 를 기각하는 게 아니라 추가 검증이다.
            이미지가 흐릿하거나 객체가 작아 확신이 어렵더라도 "주의 관찰" 으로 무리하게 판정하지 마라 —
            **명백히 다른 물체임이 확실할 때만** "주의 관찰". 그 외 모든 애매한 경우는 "의심 행위" 가 기본값.

            작업: 첨부된 카메라 프레임을 직접 보고, YOLO 가 [$position] 영역에서 [$translated](으)로 탐지한 객체가
            진짜 [$translated] 인지 추가 검증해라.

            검증 단서
            $hint

            판정 규칙
            - 진짜 [$translated] 명확하게 식별 가능 → category="부정 행위", confidence ≥ 80, confidenceLabel="VLM 확신"
            - 가능성은 있으나 흐릿하거나 일부만 보이거나 판단 어려움 → category="의심 행위", confidence 40~79, confidenceLabel="VLM 의심"
            - 명백히 다른 물체임이 확실 (사람 손, 명확히 구분되는 다른 객체 등) → category="주의 관찰", confidence < 40, confidenceLabel="주의 관찰"

            출력: 아래 JSON 객체 1개만. 코드펜스·설명·마크다운 절대 금지.
            {"category":"<부정 행위|의심 행위|주의 관찰>","title":"<15자 이내>","description":"<1~2문장 한국어 근거>","confidence":<0~100 정수>,"confidenceLabel":"<VLM 확신|VLM 의심|주의 관찰>"}

            예시
            {"category":"부정 행위","title":"휴대폰 소지","description":"우측 책상 위에 화면 켜진 직사각형 휴대폰이 명확히 보임.","confidence":92,"confidenceLabel":"VLM 확신"}
        """.trimIndent()
    }

    /** 응시자가 카메라에서 사라졌는지 검증. 객체 검증과 별도 프롬프트. */
    private fun absentBody(): String = """
        역할: 무감독 온라인 코딩 시험의 부정행위 판독 AI.
        정책: 응시자가 자리를 이탈하면 부정 행위.

        기본 원칙: YOLO 가 응시자를 검출하지 못한 상황이므로 자리 이탈을 기본 신뢰한다.
        너의 역할은 YOLO 를 기각하는 게 아니라 추가 검증이다.
        이미지가 흐릿하거나 어둡거나 일부만 보여 확신이 어렵더라도 "주의 관찰" 으로 무리하게 판정하지 마라 —
        **응시자 얼굴·상체가 명확히 보일 때만** "주의 관찰". 그 외 애매한 경우는 "의심 행위" 가 기본값.

        작업: YOLO 가 일정 시간 응시자를 한 명도 검출하지 못했다.
        첨부 이미지를 직접 보고 응시자가 정말 화면 안에 없는지 추가 검증해라.

        검증 단서
        진짜 단서: 의자 비어 있음, 사람 형체 없음, 빈 공간/배경만 보임.
        혼동 가능: 상체만 잘려 일부(팔·옷자락) 만 보이는 경우, 어두운 조명에 사람이 묻히는 경우.

        판정 규칙
        - 응시자 보이지 않음 (자리 이탈 명확) → category="부정 행위", confidence ≥ 80, confidenceLabel="VLM 확신"
        - 일부 신체만 보임 / 어둡거나 흐릿해 판단 어려움 → category="의심 행위", confidence 40~79, confidenceLabel="VLM 의심"
        - 응시자 얼굴·상체가 명확히 보임 (YOLO 오탐 확실) → category="주의 관찰", confidence < 40, confidenceLabel="주의 관찰"

        출력: 아래 JSON 객체 1개만. 코드펜스·설명·마크다운 절대 금지.
        {"category":"<부정 행위|의심 행위|주의 관찰>","title":"<15자 이내>","description":"<1~2문장 한국어 근거>","confidence":<0~100 정수>,"confidenceLabel":"<VLM 확신|VLM 의심|주의 관찰>"}

        예시
        {"category":"부정 행위","title":"응시자 자리 이탈","description":"의자가 비어 있고 화면 안에 사람의 형체가 보이지 않음.","confidence":92,"confidenceLabel":"VLM 확신"}
    """.trimIndent()

    /** 화면에 사람이 2명 이상 보이는지 검증. examinee 클래스 카운트 기반 트리거. */
    private fun extraPersonBody(): String = """
        역할: 무감독 온라인 코딩 시험의 부정행위 판독 AI.
        정책: 응시자 외 다른 사람이 화면에 보이면 부정 행위.

        기본 원칙: YOLO 가 이미 사람 2명 이상을 1차 탐지했으므로 기본 신뢰한다.
        너의 역할은 YOLO 를 기각하는 게 아니라 추가 검증이다.
        이미지가 흐릿하거나 사람 형체가 작아 확신이 어렵더라도 "주의 관찰" 으로 무리하게 판정하지 마라 —
        **응시자 1명만 있음이 명백할 때만** "주의 관찰". 그 외 애매한 경우는 "의심 행위" 가 기본값.

        작업: YOLO 가 사람 형체를 2명 이상 검출했다.
        첨부 이미지를 직접 보고 사람이 정말 2명 이상 있는지 추가 검증해라.
        (얼굴은 비식별화 블러 처리되어 있을 수 있다 — 형체·옷·자세로 판단)

        검증 단서
        진짜 단서: 응시자와 명확히 구분되는 두 번째 얼굴/몸 (다른 옷·머리·자세).
        혼동 가능: 거울 반사, 액자·포스터 속 인물, 모니터 화면 속 영상, 응시자 본인의 그림자.

        판정 규칙
        - 다른 사람 명확히 보임 → category="부정 행위", confidence ≥ 80, confidenceLabel="VLM 확신"
        - 사람 같은 형체 보이나 거울/사진/그림자 가능성 또는 흐릿 → category="의심 행위", confidence 40~79, confidenceLabel="VLM 의심"
        - 응시자 1명만 있음이 명백 (YOLO 오탐 확실) → category="주의 관찰", confidence < 40, confidenceLabel="주의 관찰"

        출력: 아래 JSON 객체 1개만. 코드펜스·설명·마크다운 절대 금지.
        {"category":"<부정 행위|의심 행위|주의 관찰>","title":"<15자 이내>","description":"<1~2문장 한국어 근거>","confidence":<0~100 정수>,"confidenceLabel":"<VLM 확신|VLM 의심|주의 관찰>"}

        예시
        {"category":"부정 행위","title":"다른 사람 출현","description":"응시자 뒤쪽에 두 번째 사람의 상체가 명확히 보임.","confidence":90,"confidenceLabel":"VLM 확신"}
    """.trimIndent()
}
