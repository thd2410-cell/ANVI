package com.ssafy.anvi.core.ai

/**
 * Gemma4.md의 설계를 바탕으로 YOLO의 감지 데이터를 VLM용 자연어 쿼리로 변환하는 클래스입니다.
 */
class AnviQueryGenerator {

    /**
     * YOLO x, y 좌표(0.0~1.0)를 사람이 이해하는 공간 이름(Spatial Name)으로 변환합니다.
     */
    fun getPositionName(x: Float, y: Float): String {
        val horizontal = if (x < 0.33f) "좌측" else if (x < 0.66f) "중앙" else "우측"
        val vertical = if (y < 0.33f) "상단" else if (y < 0.66f) "중간" else "하단"
        return "$horizontal $vertical"
    }

    /**
     * YOLO 객체명(영어)을 직관적인 한국어 금지 물품명으로 번역합니다.
     */
    private fun translateObj(obj: String): String {
        return when (obj) {
            "cell phone" -> "스마트폰"
            "book" -> "책(수험서/노트)"
            "laptop" -> "노트북(전자기기)"
            else -> obj
        }
    }

    /**
     * 최종 쿼리 생성 (Dynamic Query Generation)
     * @param objectName 감지된 물체 이름 (예: 스마트폰)
     * @param x 객체의 중심 x 좌표 (0.0~1.0)
     * @param y 객체의 중심 y 좌표 (0.0~1.0)
     * @param gazeDir 응시자의 시선 방향 (예: 정면 이탈, 우측 하단 주시)
     * @param duration 해당 상황이 지속된 시간 (초)
     */
    fun generate(
        objectName: String,
        x: Float,
        y: Float,
        gazeDir: String,
        duration: Int
    ): String {
        val position = getPositionName(x, y)
        val translatedName = translateObj(objectName)
        
        // Gemma-IT(Instruction Tuned) 모델 전용 프롬프트 템플릿 적용
        return "<start_of_turn>user\n" + """
            다음은 '무감독(오픈북 절대 아님)' 시험의 보안 카메라 상황이야. (모든 전자기기와 책, 종이는 엄격히 금지됨)
            - 적발된 물체: [${translatedName}]이(가) 화면의 [${position}] 영역에서 적발됨.
            - 시선 상황: 응시자의 시선이 [${gazeDir}] 방향으로 고정됨.
            
            이건 100% 규정 위반이야. 위 정보를 바탕으로 "어떤 물건을 사용해서 부정행위가 적발되었는지" 딱 한 줄(15자 이내)로 짧고 강하게 판독 결과만 선언해. (예: 스마트폰 사용 부정행위 적발)
        """.trimIndent() + "\n<end_of_turn>\n<start_of_turn>model\n"
    }
}
