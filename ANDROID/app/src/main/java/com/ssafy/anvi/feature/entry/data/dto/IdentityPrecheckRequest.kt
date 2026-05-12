package com.ssafy.anvi.feature.entry.data.dto

// ocr로 추출한 이름을 시험 응시자 정보와 대조하기 위해 identity precheck api로 보낸다.
data class IdentityPrecheckRequest(
    val extractedName: String,
)
