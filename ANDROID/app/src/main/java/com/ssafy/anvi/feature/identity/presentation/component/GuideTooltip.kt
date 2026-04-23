package com.ssafy.anvi.feature.identity.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun GuideTooltip(
    text: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = text,
        color = Color.LightGray,
        fontSize = 12.sp,
        modifier = modifier
            .graphicsLayer { rotationZ = 90f }
            .background(
                color = Color(0xFF202329).copy(alpha = 0.95f),
                shape = RoundedCornerShape(8.dp),
            )
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}
