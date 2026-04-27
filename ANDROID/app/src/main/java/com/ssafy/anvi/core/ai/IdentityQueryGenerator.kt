package com.ssafy.anvi.core.ai

/**
 * 신분증 정보 추출을 위해 Gemma VLM에 전달할 쿼리를 생성하는 클래스.
 */
class IdentityQueryGenerator {

    /**
     * OCR로 추출된 텍스트에서 정보를 정제하기 위한 Instruction-Tuning 프롬프트를 생성합니다.
     */
    fun generateOcrQuery(rawText: String): String {
        return "<start_of_turn>user\n" + """
            다음은 사용자의 신분증(주민등록증 또는 운전면허증)에서 추출한 비정형 텍스트야. 
            이 텍스트에서 다음 정보를 찾아서 답변해줘:
            1. 성명 (Name)
            2. 생년월일 (6자리, YYMMDD 형식)
            
            [추출된 텍스트]
            ${rawText}

            답변은 반드시 다음 형식을 지켜줘:
            성명: [이름]
            생년월일: [6자리 숫자]

            불필요한 설명은 하지 말고 위 형식만 딱 맞춰서 출력해.
        """.trimIndent() + "\n<end_of_turn>\n<start_of_turn>model\n"
    }

    /**
     * VLM 답변 문자열에서 이름과 생년월일을 파싱합니다.
     */
    fun parseResponse(response: String): Pair<String, String> {
        var name = "추출 실패"
        var birth = "000000"

        // 정규식을 사용하여 VLM의 다양한 포맷 (ex: **성명:** 홍길동, 성명 : 김싸피, 성명=이순신) 처리
        val nameRegex = Regex("""성명\s*[:=\-]?\s*\*?\*?\s*([가-힣a-zA-Z]+)""")
        val birthRegex = Regex("""생년월일\s*[:=\-]?\s*\*?\*?\s*(\d{6})""")

        val nameMatch = nameRegex.find(response)
        if (nameMatch != null) {
            name = nameMatch.groupValues[1].trim()
        }

        val birthMatch = birthRegex.find(response)
        if (birthMatch != null) {
            birth = birthMatch.groupValues[1].trim()
        } else {
            // 폴백: 응답 내에 있는 연속된 6자리 숫자를 생년월일로 추정
            val fallbackMatch = Regex("""\b(\d{6})\b""").find(response)
            if (fallbackMatch != null) {
                birth = fallbackMatch.groupValues[1]
            }
        }

        return Pair(name, birth)
    }
}
