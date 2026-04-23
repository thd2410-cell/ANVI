package com.ssafy.anvi.feature.registration.presentation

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
                Box(
                    modifier = Modifier
                        .size(AppSize.backButtonSize)
                        .background(Color.White, CircleShape)
                        .border(AppStroke.thin, AppColors.controlBorder, CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "‹",
                        color = AppColors.textPrimary,
                        style = AppTypographyTokens.sectionTitle,
                        modifier = Modifier.padding(bottom = AppSpacing.xxs)
                    )
                }

                Text(
                    text = "액세스 PIN 입력",
                    color = AppColors.textPrimary,
                    style = AppTypographyTokens.screenTitle,
                    modifier = Modifier.padding(start = AppSpacing.lg)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.section))

            Text(
                text = "본인 확인",
                color = AppColors.textPrimary,
                style = AppTypographyTokens.sectionTitle
            )
            Spacer(modifier = Modifier.height(AppSpacing.md))
            Text(
                text = "시험 감독관에게 받은 6자리 PIN 번호를 입력하여 안전하게",
                color = AppColors.textSecondary,
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal)
            )
            Text(
                text = "인증을 시작해 주세요.",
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
                    text = "시험 입장하기",
                    style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
            }

            Spacer(modifier = Modifier.height(AppSpacing.lg))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = "도움이 필요하신가요? ",
                    color = AppColors.textSecondary,
                    style = AppTypographyTokens.bodySmall
                )
                Text(
                    text = "감독관에게 문의하기",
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
                label = "삭제",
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
