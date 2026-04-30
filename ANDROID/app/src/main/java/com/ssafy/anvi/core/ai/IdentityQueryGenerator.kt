package com.ssafy.anvi.core.ai

/**
 * 신분증 정보 추출을 위해 Gemma VLM에 전달할 쿼리를 생성하는 클래스.
 */
class IdentityQueryGenerator {

    companion object {
        private const val UNKNOWN_NAME  = "추출 실패"
        private const val UNKNOWN_BIRTH = "000000"
    }

    fun generateOcrQuery(rawText: String): String {
        val source = """
            [입력: OCR 텍스트]
            ${rawText}
        """.trimIndent()
        return buildPrompt(source)
    }

    private fun buildPrompt(source: String): String {
        return "<start_of_turn>user\n" + """
            아래 입력에서 [이름]과 [생년월일 6자리]를 추출해.

            $source

            [필수 지침]
            1. 이름: 한글 2~4자만 추출. (한자/영문/괄호 내용 절대 제외)
            2. 생년월일: 주민등록번호 패턴(######-#######)을 찾아 그 앞의 **6자리 숫자만** 추출해.
            3. **주의**: '발급일자'(예: XXXX.XX.XX)나 '면허번호'(예: XX-XX-XXXXXX-XX)는 생년월일이 아니므로 무시해.
            4. **힌트**: 생년월일은 90% 이상 이름 바로 아래 또는 이름 근처에 있어.
            5. **중요**: 아무런 설명 없이 오직 아래 형식으로 딱 두 줄만 답변해. 생년월일은 반드시 6자리여야 해.

            [출력 형식]
            이름: [한글이름]
            생년월일: [6자리숫자]
        """.trimIndent() + "\n<end_of_turn>\n<start_of_turn>model\n"
    }

    /**
     * 답변 문자열에서 정보를 파싱합니다.
     * - VLM 응답: "이름: 홍길동" / "생년월일: 991028" 라벨 우선
     * - OCR 원문: 라벨이 없으면 주민번호 라인 주변 한글 라인 탐색
     */
    fun parseResponse(text: String, backupText: String = ""): Pair<String, String> {
        val labeledNameRegex = Regex("""(?:이름|성명|Name)\s*[:=]\s*([가-힣]{2,4})""")
        val labeledBirthRegex = Regex("""(?:생년월일|주민번호|생일|Birth)\s*[:=]\s*\b(\d{6,8})\b""")

        val labeledName = labeledNameRegex.find(text)?.groupValues?.get(1)?.trim()
        val labeledBirth = labeledBirthRegex.find(text)?.groupValues?.get(1)?.let {
            if (it.length == 8) it.substring(2) else it
        }

        // VLM 답변이 완벽하면 즉시 반환
        if (labeledName != null && labeledBirth != null) {
            return Pair(labeledName, labeledBirth)
        }

        // VLM 답변이 부실하면 backupText(원본 OCR) 또는 현재 text에서 라인 단위 재검색
        val sourceToSearch = if (backupText.isNotBlank()) backupText else text
        val (rawName, rawBirth) = parseFromLines(sourceToSearch)
        
        return Pair(labeledName ?: rawName, labeledBirth ?: rawBirth)
    }

    /**
     * OCR 원문 라인 단위 파싱.
     */
    private fun parseFromLines(rawText: String): Pair<String, String> {
        val lines = rawText.lines().map { it.trim() }.filter { it.isNotBlank() }
        var name = UNKNOWN_NAME
        var birth = UNKNOWN_BIRTH

        // 1. 생년월일 탐색
        val juminStrict = Regex("""(\d{6})\s*[-\s]\s*[1-4]""")
        val juminLoose = Regex("""(\d{6})\s*-\s*\d""")
        val licenseNumberPattern = Regex("""\d{2}[-\s]\d{2}[-\s]\d{6}[-\s]\d{1,2}""")

        var juminLineIndex = -1
        
        // 1단계: 엄격 패턴
        for ((index, line) in lines.withIndex()) {
            if (licenseNumberPattern.containsMatchIn(line)) continue
            juminStrict.find(line)?.let {
                val candidate = it.groupValues[1]
                if (isValidDate(candidate)) {
                    birth = candidate
                    juminLineIndex = index
                }
            }
            if (juminLineIndex != -1) break
        }
        
        // 2단계: 느슨한 패턴
        if (juminLineIndex == -1) {
            for ((index, line) in lines.withIndex()) {
                if (licenseNumberPattern.containsMatchIn(line)) continue
                juminLoose.find(line)?.let {
                    val candidate = it.groupValues[1]
                    if (isValidDate(candidate)) {
                        birth = candidate
                        juminLineIndex = index
                    }
                }
                if (juminLineIndex != -1) break
            }
        }

        // 2. 이름 탐색
        // 2-1. 주민번호 근처 탐색 우선
        if (juminLineIndex != -1) {
            val offsets = listOf(-1, 1, -2, 2, -3, 3)
            for (offset in offsets) {
                val i = juminLineIndex + offset
                if (i !in lines.indices) continue
                extractKoreanName(lines[i])?.let {
                    name = it
                    break
                }
            }
        }

        // 2-2. 주민번호 근처에서 못 찾았거나 주민번호를 못 찾은 경우 전체 탐색
        if (name == UNKNOWN_NAME) {
            for (line in lines) {
                extractKoreanName(line)?.let {
                    name = it
                    break
                }
            }
        }

        return Pair(name, birth)
    }

    /**
     * YYMMDD 6자리가 유효한 날짜인지 검사 (00월, 32일 등 방지)
     */
    private fun isValidDate(dateStr: String): Boolean {
        if (dateStr.length != 6) return false
        val mm = dateStr.substring(2, 4).toIntOrNull() ?: return false
        val dd = dateStr.substring(4, 6).toIntOrNull() ?: return false
        
        return (mm in 1..12) && (dd in 1..31)
    }

    /**
     * 라인에서 한글 이름(2~4자) 후보를 추출.
     * - 괄호 내용(한자 또는 OCR 오인식) 제거: "이용호(추봇)" → "이용호"
     * - 숫자/영문 포함 시 reject (주소·번호 라인 차단)
     * - 발급기관·주소·문서명 블랙리스트 reject
     */
    private fun extractKoreanName(line: String): String? {
        val cleaned = line
            .replace(Regex("""\([^)]*\)?"""), "")
            .replace(Regex("""[()]"""), "")
            .trim()

        // 숫자가 포함된 라인은 이름일 확률이 낮음 (주소나 번호)
        if (cleaned.any { it.isDigit() }) return null
        
        // 한글만 남기기
        val korean = cleaned.filter { it in '가'..'힣' }
        if (korean.length !in 2..4) return null

        val blacklist = listOf(
            "청장", "시장", "군수", "구청장", "지방", "경찰",
            "광역", "특별", "북구", "남구", "동구", "서구", "중구",
            "북도", "남도", "전라", "경상", "충청", "강원", "경기",
            "교육", "교통", "한국", "공사", "공단",
            "맨션", "아파트", "오피스텔", "빌라", "빌딩", "주택", "타운", "캐슬", "팰리스",
            "주민등록", "운전면허", "여권", "자격증", "공인", "정보통신",
            "적성검사", "성명", "이름", "생년월일", "재발급", "갱신", "유효기간", "사진", "입회"
        )
        if (blacklist.any { korean.contains(it) }) return null

        return korean
    }
}
