package com.ssafy.anvi.feature.entry.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.R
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
    errorMessage: String? = null,
    isLoading: Boolean = false,
    showMockEntryButton: Boolean = false,
    onMockEntryClick: () -> Unit = {},
    onEnterExamClick: (String) -> Unit = {}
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
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = AppSpacing.xlPlus, vertical = AppSpacing.lg),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BackCircleButton(
                        onClick = onBack,
                    )

                    Text(
                        text = "PIN 입력",
                        color = AppColors.textPrimary,
                        style = AppTypographyTokens.screenTitle,
                        modifier = Modifier.padding(start = AppSpacing.lg)
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.section))

                Text(
                    text = "지급 받은 PIN 번호를 입력해주세요",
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
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Column {
                    if (errorMessage != null) {
                        Text(
                            text = errorMessage,
                            color = Color(0xFFD32F2F),
                            style = AppTypographyTokens.bodySmall
                        )
                        Spacer(modifier = Modifier.height(AppSpacing.md))
                    }

                    Button(
                        onClick = { onEnterExamClick(pin) },
                        enabled = pin.length == 6 && !isLoading,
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
                            text = if (isLoading) "로그인 중..." else "시험 입장하기",
                            style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }

                    if (showMockEntryButton) {
                        Spacer(modifier = Modifier.height(AppSpacing.md))

                        Button(
                            onClick = onMockEntryClick,
                            enabled = !isLoading,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(AppSize.buttonHeight),
                            shape = RoundedCornerShape(AppRadius.mdLg),
                            elevation = ButtonDefaults.buttonElevation(
                                defaultElevation = AppElevation.none,
                                pressedElevation = AppElevation.none
                            ),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF2B2F36),
                                contentColor = AppColors.textInverse,
                                disabledContainerColor = AppColors.gray,
                                disabledContentColor = AppColors.textSecondary.copy(alpha = 0.8f)
                            )
                        ) {
                            Text(
                                text = "테스트용 진입",
                                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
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
            }
        }

        NumberPad(
            onDigitClick = { digit ->
                if (pin.length < 6) {
                    pin += digit
                }
            },
            onClearAllClick = { pin = "" },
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
            .aspectRatio(1f)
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
    onClearAllClick: () -> Unit,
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
            KeypadButton(
                label = "전체 삭제",
                modifier = Modifier.weight(1f),
                containerColor = Color.Transparent,
                onClick = onClearAllClick
            )
            KeypadButton(
                label = "0",
                modifier = Modifier.weight(1f),
                onClick = { onDigitClick("0") }
            )
            KeypadIconButton(
                modifier = Modifier.weight(1f),
                containerColor = Color.Transparent,
                onClick = onDeleteClick
            )
        }
    }
}

@Composable
private fun KeypadIconButton(
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White,
    onClick: () -> Unit
) {
    Box(
        modifier = modifier
            .aspectRatio(1.5f)
            .background(containerColor, RoundedCornerShape(AppRadius.xlg))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = R.drawable.pin_back),
            contentDescription = "삭제",
            modifier = Modifier
                .size(32.dp)
                .rotate(180f)
        )
    }
}

@Composable
private fun KeypadButton(
    label: String,
    modifier: Modifier = Modifier,
    containerColor: Color = Color.White,
    onClick: () -> Unit
) {
    BoxWithConstraints(
        modifier = modifier
            .aspectRatio(1.5f)
            .background(containerColor, RoundedCornerShape(AppRadius.xlg))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val textStyle = if (label == "전체 삭제") {
            when {
                maxWidth < 72.dp -> AppTypographyTokens.bodySmall
                maxWidth < 96.dp -> AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal)
                else -> AppTypographyTokens.sectionTitle.copy(fontWeight = FontWeight.Normal)
            }
        } else {
            AppTypographyTokens.sectionTitle.copy(fontWeight = FontWeight.Normal)
        }

        Text(
            text = label,
            color = AppColors.textPrimary,
            style = textStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}



