package com.ssafy.anvi.feature.identity.ocr.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Composable
fun ShutterButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // 카메라 촬영(셔터) 액션을 수행하는 원형 버튼
    Box(
        modifier = modifier
            // 바깥쪽 원: 흰색 테두리 느낌
            .size(58.dp)
            .border(3.dp, Color.White.copy(alpha = 0.95f), CircleShape)
            .background(Color.Transparent, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        // 안쪽 원: 셔터 눌림 영역
        Box(
            modifier = Modifier
                .size(44.dp)
                .background(Color(0xFFF3F3F3), CircleShape)
        )
    }
}
