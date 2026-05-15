package com.ssafy.anvi.feature.entry.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.min
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppElevation
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.core.ui.BackCircleButton

// DeviceCheckScreen 의 BASE 값과 동일하게 잡아 두 화면이 같은 스케일 곡선을 따른다.
private const val ENTRY_BASE_WIDTH_DP = 480f
private const val ENTRY_BASE_HEIGHT_DP = 1040f
private const val EXAM_CANCELLED = "EXAM-002"
private const val EXAM_ENDED = "EXAM-004"
private const val EXAM_ALREADY_STARTED = "EXAM-006"

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AnviPinInputScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    errorCode: String? = null,
    errorMessage: String? = null,
    isLoading: Boolean = false,
    showMockEntryButton: Boolean = false,
    onMockEntryClick: () -> Unit = {},
    onBlockedHome: () -> Unit = {},
    onEnterExamClick: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var pin by remember { mutableStateOf("") }
    var isKeypadVisible by remember { mutableStateOf(false) }

    // DeviceCheckScreen 과 동일한 스케일 공식으로 뒤로가기 버튼 크기/상단 여백을 통일한다.
    val configuration = LocalConfiguration.current
    val widthScale = configuration.screenWidthDp / ENTRY_BASE_WIDTH_DP
    val heightScale = configuration.screenHeightDp / ENTRY_BASE_HEIGHT_DP
    val layoutScale = min(widthScale, heightScale).coerceIn(0.84f, 1.18f)
    val screenVerticalPadding = (AppSpacing.lg * layoutScale).coerceAtLeast(AppSpacing.md)
    val topBarButtonSize = (AppSpacing.giant * layoutScale).coerceAtLeast(AppSpacing.xlPlus)

    val clipboardManager = LocalClipboardManager.current
    val blockedMessage = blockedDialogMessage(errorCode)
    val pasteFromClipboard: () -> Unit = {
        val raw = clipboardManager.getText()?.text.orEmpty()
        val digitsOnly = raw.filter { it.isDigit() }.take(6)
        if (digitsOnly.isNotEmpty()) {
            pin = digitsOnly
        }
    }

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
                .padding(horizontal = AppSpacing.xlPlus, vertical = screenVerticalPadding),
        ) {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BackCircleButton(
                        onClick = onBack,
                        size = topBarButtonSize,
                    )

                    Text(
                        text = "PIN 입력",
                        color = AppColors.textPrimary,
                        style = AppTypographyTokens.screenTitle.scaled(layoutScale),
                        modifier = Modifier.padding(
                            start = (AppSpacing.lg * layoutScale).coerceAtLeast(AppSpacing.md)
                        )
                    )
                }

                Spacer(modifier = Modifier.height(AppSpacing.section))

                Text(
                    text = "지급 받은 PIN 번호를 입력해주세요",
                    color = AppColors.textSecondary,
                    style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal),
                )

                Spacer(modifier = Modifier.height(AppSpacing.xlPlus))

                Row(
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                    modifier = Modifier.combinedClickable(
                        onClick = { isKeypadVisible = true },
                        onLongClick = pasteFromClipboard,
                    ),
                ) {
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

            Spacer(modifier = Modifier.height(AppSpacing.xxxl))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center
            ) {
                Column {
                    if (errorMessage != null && blockedMessage == null) {
                        Text(
                            text = errorMessage,
                            color = Color(0xFFD32F2F),
                            style = AppTypographyTokens.bodySmall
                        )
                        Spacer(modifier = Modifier.height(AppSpacing.md))
                    }

                    if (!isKeypadVisible) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                        ) {
                            TextButton(onClick = pasteFromClipboard) {
                                Text(
                                    text = "붙여넣기",
                                    color = AppColors.primary,
                                    style = AppTypographyTokens.bodySmall.copy(fontWeight = FontWeight.Bold),
                                )
                            }
                        }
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

        if (isKeypadVisible) {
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

    if (blockedMessage != null) {
        AlertDialog(
            onDismissRequest = onBlockedHome,
            title = {
                Text(text = "시험 입장 불가")
            },
            text = {
                Text(text = blockedMessage)
            },
            confirmButton = {
                TextButton(onClick = onBlockedHome) {
                    Text(text = "확인")
                }
            },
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
            .padding(AppSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)
    ) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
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
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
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
            .aspectRatio(2f)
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
            .aspectRatio(2f)
            .background(containerColor, RoundedCornerShape(AppRadius.xlg))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        val textStyle = if (label == "전체 삭제") {
            AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal)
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

// 1080x2340 @ 6.1" 디스플레이 → dpi ≈ 422 (sqrt(1080^2 + 2340^2) / 6.1).
// Compose Preview device spec 은 px+dpi 조합으로 실제 기기 비율을 그대로 재현.
private const val PHONE_6_1_INCH = "spec:width=1080px,height=2340px,dpi=422"

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "PIN Input - Default (6.1\")",
)
@Composable
private fun AnviPinInputScreenPreview() {
    ANVITheme(dynamicColor = false) {
        AnviPinInputScreen(onBack = {})
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "PIN Input - Error (6.1\")",
)
@Composable
private fun AnviPinInputScreenErrorPreview() {
    ANVITheme(dynamicColor = false) {
        AnviPinInputScreen(
            onBack = {},
            errorMessage = "PIN 번호가 일치하지 않습니다.",
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "PIN Input - Loading (6.1\")",
)
@Composable
private fun AnviPinInputScreenLoadingPreview() {
    ANVITheme(dynamicColor = false) {
        AnviPinInputScreen(
            onBack = {},
            isLoading = true,
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "PIN Input - Mock Button (6.1\")",
)
@Composable
private fun AnviPinInputScreenMockPreview() {
    ANVITheme(dynamicColor = false) {
        AnviPinInputScreen(
            onBack = {},
            showMockEntryButton = true,
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "PIN Input - Blocked Started (6.1\")",
)
@Composable
private fun AnviPinInputScreenBlockedStartedPreview() {
    ANVITheme(dynamicColor = false) {
        AnviPinInputScreen(
            onBack = {},
            errorCode = EXAM_ALREADY_STARTED,
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "PIN Input - Blocked Ended (6.1\")",
)
@Composable
private fun AnviPinInputScreenBlockedEndedPreview() {
    ANVITheme(dynamicColor = false) {
        AnviPinInputScreen(
            onBack = {},
            errorCode = EXAM_ENDED,
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "PIN Input - Blocked Cancelled (6.1\")",
)
@Composable
private fun AnviPinInputScreenBlockedCancelledPreview() {
    ANVITheme(dynamicColor = false) {
        AnviPinInputScreen(
            onBack = {},
            errorCode = EXAM_CANCELLED,
        )
    }
}

// DeviceCheckScreen 과 동일 공식 — lineHeight가 NaN일 때만 fontSize 와 함께 스케일한다.
private fun TextStyle.scaled(scale: Float): TextStyle {
    val normalizedScale = scale.coerceIn(0.84f, 1.18f)
    val scaledFontSize = if (fontSize.value.isNaN()) fontSize else (fontSize.value * normalizedScale).sp
    val scaledLineHeight = if (lineHeight.value.isNaN()) lineHeight else (lineHeight.value * normalizedScale).sp
    return copy(fontSize = scaledFontSize, lineHeight = scaledLineHeight)
}

private fun blockedDialogMessage(code: String?): String? = when (code) {
    EXAM_ALREADY_STARTED -> "이미 시작된 시험입니다.\n시험에 재입장할 수 없습니다."
    EXAM_ENDED -> "이미 종료된 시험입니다."
    EXAM_CANCELLED -> "취소된 시험입니다."
    else -> null
}
