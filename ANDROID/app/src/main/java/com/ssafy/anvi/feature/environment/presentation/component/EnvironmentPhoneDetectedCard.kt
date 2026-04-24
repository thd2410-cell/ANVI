package com.ssafy.anvi.feature.environment.presentation.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens

@Composable
fun EnvironmentPhoneDetectedCard(
    label: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(82.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(188.dp)
                .fillMaxHeight()
                .border(
                    width = AppStroke.bold,
                    color = AppColors.errorText,
                    shape = RoundedCornerShape(10.dp),
                ),
        )

        Box(
            modifier = Modifier
                .width(52.dp)
                .fillMaxHeight()
                .background(
                    color = AppColors.errorText,
                    shape = RoundedCornerShape(10.dp),
                ),
        ) {
            Text(
                text = label,
                style = AppTypographyTokens.bodyMedium,
                color = AppColors.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .align(Alignment.Center)
                    .graphicsLayer { rotationZ = 90f },
            )
        }
    }
}
