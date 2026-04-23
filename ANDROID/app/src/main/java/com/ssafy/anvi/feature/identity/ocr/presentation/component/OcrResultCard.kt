package com.ssafy.anvi.feature.identity.ocr.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun OcrResultCard(
    title: String = "OCR 추출 정보",
    name: String,
    residentIdMasked: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .background(
                color = Color(0xFFF4F4F4),
                shape = RoundedCornerShape(14.dp),
            )
            .padding(horizontal = 18.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = title,
            fontSize = 20.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color(0xFF1F1F23),
        )
        Text(
            text = "이름: $name",
            fontSize = 14.sp,
            color = Color(0xFF33363D),
        )
        Text(
            text = "주민등록번호: $residentIdMasked",
            fontSize = 14.sp,
            color = Color(0xFF33363D),
        )
    }
}
