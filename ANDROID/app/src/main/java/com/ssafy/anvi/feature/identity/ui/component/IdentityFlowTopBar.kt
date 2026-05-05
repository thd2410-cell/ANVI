package com.ssafy.anvi.feature.identity.ui.component

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.ui.BackCircleButton

@Composable
fun IdentityFlowTopBar(
    onBackClick: (() -> Unit)?,
    onHomeClick: () -> Unit,
    rotateButtons: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = AppSpacing.lg, vertical = AppSpacing.md),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (onBackClick != null) {
            BackCircleButton(
                onClick = onBackClick,
                rotate = rotateButtons,
                size = AppSpacing.giant,
            )
        } else {
            Box(modifier = Modifier.size(AppSpacing.giant))
        }

        HomeActionButton(
            onClick = onHomeClick,
            rotate = rotateButtons,
        )
    }
}

@Composable
private fun HomeActionButton(
    onClick: () -> Unit,
    rotate: Boolean,
) {
    Box(
        modifier = Modifier
            .size(AppSpacing.giant)
            .then(
                if (rotate) {
                    Modifier.graphicsLayer { rotationZ = 90f }
                } else {
                    Modifier
                }
            )
            .background(AppColors.surface, CircleShape)
            .border(AppStroke.thin, AppColors.cardBorder, CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        // 홈 버튼도 drawable 아이콘을 사용해 다른 액션 버튼과 같은 방식으로 관리한다.
        Image(
            painter = painterResource(R.drawable.home_24),
            contentDescription = "홈",
            modifier = Modifier.size(AppSpacing.xlPlus),
        )
    }
}
