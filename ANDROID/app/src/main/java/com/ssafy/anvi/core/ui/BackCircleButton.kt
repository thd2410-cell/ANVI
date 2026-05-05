package com.ssafy.anvi.core.ui

import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke

@Composable
fun BackCircleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = AppSize.backButtonSize,
    rotate: Boolean = false,
    backgroundColor: Color = AppColors.surface,
    borderColor: Color = AppColors.controlBorder,
) {
    Box(
        modifier = modifier
            .size(size)
            .then(
                if (rotate) {
                    Modifier.graphicsLayer { rotationZ = 90f }
                } else {
                    Modifier
                },
            )
            .background(backgroundColor, CircleShape)
            .border(AppStroke.thin, borderColor, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 홈 버튼과 같은 크기 체계로 아이콘을 배치해 좌우 버튼 비율을 맞춘다.
        Image(
            painter = painterResource(R.drawable.arrow_back_24),
            contentDescription = "뒤로가기",
            modifier = Modifier.size(AppSpacing.xlPlus),
            colorFilter = null,
        )
    }
}
