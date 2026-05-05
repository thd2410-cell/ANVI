package com.ssafy.anvi.feature.entry.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppElevation
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.core.ui.BackCircleButton

@Composable
fun AnviPinInputScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onEnterExamClick: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var pin by remember { mutableStateOf("") }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = AppSpacing.xlPlus, vertical = AppSpacing.lg)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 시험 시작 진입 화면도 공용 뒤로가기 아이콘으로 통일한다.
                BackCircleButton(
                    onClick = onBack,
                )

                Text(
                    text = "?≪꽭??PIN ?낅젰",
                    color = AppColors.textPrimary,
                    style = AppTypographyTokens.screenTitle,
                    modifier = Modifier.padding(start = AppSpacing.lg)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.section))

            Text(
                text = "蹂몄씤 ?뺤씤",
                color = AppColors.textPrimary,
                style = AppTypographyTokens.sectionTitle
            )
            Spacer(modifier = Modifier.height(AppSpacing.md))
            Text(
                text = "?쒗뿕 媛먮룆愿?먭쾶 諛쏆? 6?먮━ PIN 踰덊샇瑜??낅젰?섏뿬 ?덉쟾?섍쾶",
                color = AppColors.textSecondary,
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal)
            )
            Text(
                text = "?몄쬆???쒖옉??二쇱꽭??",
                color = AppColors.textSecondary,
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal)
            )

            Spacer(modifier = Modifier.height(AppSpacing.xlPlus))

            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)) {
                repeat(6) { index ->
                    val digit = pin.getOrNull(index)?.toString() ?: "•"
                    val isActive = index == pin.length
                    PinDigitBox(
                        value = digit,
                        isActive = isActive,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(AppSpacing.xlPlus))

            Button(
                onClick = onEnterExamClick,
                enabled = pin.length == 6,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(AppSize.buttonHeight),
                shape = RoundedCornerShape(AppRadius.mdLg),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = AppElevation.none,
                    pressedElevation = AppElevation.none
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.primary,
                    contentColor = AppColors.textInverse,
                    disabledContainerColor = AppColors.gray,
                    disabledContentColor = AppColors.textSecondary.copy(alpha = 0.8f)
                )
            ) {
                Text(
                    text = "?쒗뿕 ?낆옣?섍린",
                    style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "?꾩????꾩슂?섏떊媛?? ",
                    color = AppColors.textSecondary,
                    style = AppTypographyTokens.bodySmall
                )
                Text(
                    text = "媛먮룆愿?먭쾶 臾몄쓽?섍린",
                    color = AppColors.primary,
                    style = AppTypographyTokens.bodySmall.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        NumberPad(
            onDigitClick = { digit ->
                if (pin.length < 6) {
                    pin += digit
                }
            },
            onDeleteClick = {
                if (pin.isNotEmpty()) {
                    pin = pin.dropLast(1)
                }
            }
        )
    }
}

@Composable
private fun PinDigitBox(
    value: String,
    isActive: Boolean,
    modifier: Modifier = Modifier
) {
    val borderColor = if (isActive) AppColors.primary else AppColors.controlBorder
    val backgroundColor = if (isActive) AppColors.primaryTint else Color.White
    val textColor = if (value == "•") AppColors.controlBorder else AppColors.textPrimary

    Box(
        modifier = modifier
            .height(AppSize.buttonHeight)
            .background(backgroundColor, RoundedCornerShape(AppRadius.mdLg))
            .border(AppStroke.thin, borderColor, RoundedCornerShape(AppRadius.mdLg)),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = value,
            color = textColor,
            style = AppTypographyTokens.bodyStrong
        )
    }
}

@Composable
private fun NumberPad(
    onDigitClick: (String) -> Unit,
    onDeleteClick: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(AppColors.gray)
            .padding(AppSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
            ) {
                row.forEach { digit ->
                    KeypadButton(
                        label = digit,
                        modifier = Modifier.weight(1f),
                        onClick = { onDigitClick(digit) }
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Spacer(modifier = Modifier.weight(1f))
            KeypadButton(
                label = "0",
                modifier = Modifier.weight(1f),
                onClick = { onDigitClick("0") }
            )
            KeypadButton(
                label = "??젣",
                modifier = Modifier.weight(1f),
                containerColor = AppColors.controlBorder,
                onClick = onDeleteClick
            )
        }
    }
}

@Composable
private fun KeypadButton(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .height(AppSize.keypadButtonHeight)
            .background(containerColor, RoundedCornerShape(AppRadius.xlg))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = AppColors.textPrimary,
            style = AppTypographyTokens.sectionTitle.copy(fontWeight = FontWeight.Normal)
        )
    }
}



