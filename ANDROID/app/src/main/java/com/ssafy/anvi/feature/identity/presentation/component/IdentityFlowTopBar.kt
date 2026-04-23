package com.ssafy.anvi.feature.identity.presentation.component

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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens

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
            CircleActionButton(
                label = "<",
                onClick = onBackClick,
                rotate = rotateButtons,
            )
        } else {
            Box(modifier = Modifier.size(AppSpacing.giant))
        }

        CircleActionButton(
            label = "⌂",
            onClick = onHomeClick,
            rotate = rotateButtons,
        )
    }
}

@Composable
private fun CircleActionButton(
    label: String,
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
        Text(
            text = label,
            style = AppTypographyTokens.bodyMedium,
            color = AppColors.textSecondary,
        )
    }
}
