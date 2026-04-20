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
        
        return """
            다음은 AI 카메라가 감지한 현재 시험장 상황 메타데이터야.
            - 물체 감지: [${objectName}]이(가) 화면의 [${position}] 영역에서 감지됨.
            - 시선 추적: 응시자의 시선이 [${gazeDir}] 방향으로 [${duration}]초 동안 지속됨.
            
            위 정보를 바탕으로, 현재 응시자가 해당 물체를 이용하여 부정행위를 저지르고 있을 확률이 높은지 상황을 정밀하게 분석해줘.
        """.trimIndent()
    }
}
