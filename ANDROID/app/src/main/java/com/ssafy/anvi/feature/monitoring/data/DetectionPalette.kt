package com.ssafy.anvi.feature.monitoring.data

import androidx.compose.ui.graphics.Color

/**
 * YOLO 감지 결과 시각화의 통일된 디자인 토큰.
 *
 * 클래스별 식별 색 + 한글 표시명을 한 곳에서 관리해
 * 시험 진행 / 카메라 세팅 / 주변 환경 촬영 세 화면이 같은 박스 색·라벨을 공유한다.
 *
 * 색은 의미(부정/정상)가 아닌 **클래스 식별** 용도다.
 * 부정 여부는 [ObjectDetector.ANVI_CHEATING_CLASS_IDS] 로 별도 판정한다.
 */
object DetectionPalette {
    val BOOK = Color(0xFF80E5C8)
    val CELL_PHONE = Color(0xFFE5384F)
    val EARPHONE = Color(0xFF1F2A4A)
    val EXAMINEE = Color(0xFF7DEC36)
    val EXTRA_PERSON = Color(0xFF5BA8E0)
    val LAPTOP = Color(0xFFE68A2E)
    val MASK = Color(0xFFF9E04C)
    val SMARTWATCH = Color(0xFFD040D0)
    val UNKNOWN = Color(0xFF9E9E9E)

    fun colorFor(className: String): Color = when (normalize(className)) {
        "book" -> BOOK
        "cell_phone" -> CELL_PHONE
        "earphone" -> EARPHONE
        "examinee" -> EXAMINEE
        "extra_person" -> EXTRA_PERSON
        "laptop" -> LAPTOP
        "mask" -> MASK
        "smartwatch" -> SMARTWATCH
        else -> UNKNOWN
    }

    fun koreanLabel(className: String): String = when (normalize(className)) {
        "book" -> "책"
        "cell_phone" -> "휴대폰"
        "earphone" -> "이어폰"
        "examinee" -> "응시자"
        "extra_person" -> "다른 사람"
        "laptop" -> "노트북"
        "mask" -> "마스크"
        "smartwatch" -> "스마트워치"
        else -> className
    }

    private fun normalize(name: String): String = name.lowercase().replace(' ', '_')
}
