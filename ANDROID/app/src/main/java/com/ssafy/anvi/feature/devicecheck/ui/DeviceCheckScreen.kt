package com.ssafy.anvi.feature.devicecheck.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.core.ui.BackCircleButton
import com.ssafy.anvi.core.device.DeviceCheckItem
import com.ssafy.anvi.core.device.DeviceCheckResult
import com.ssafy.anvi.core.device.DeviceCheckStatus
import com.ssafy.anvi.core.device.DeviceStatusChecker
import kotlin.math.min

private const val DEVICE_CHECK_BASE_WIDTH_DP = 480f
private const val DEVICE_CHECK_BASE_HEIGHT_DP = 1040f

@Composable
fun DeviceCheckScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onCompleteClick: (DeviceCheckResult) -> Unit = {},
    completeButtonText: String = "점검 완료",
    isRegistering: Boolean = false,
    isSavingBatteryPrecheck: Boolean = false,
    errorMessage: String? = null,
    onRetryRegistration: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    val context = LocalContext.current
    val checker = remember(context) { DeviceStatusChecker(context.applicationContext) }
    var result by remember { mutableStateOf<DeviceCheckResult?>(null) }
    var hasRequestedPermissions by rememberSaveable { mutableStateOf(false) }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions(),
        onResult = {
            hasRequestedPermissions = true
            result = checker.check()
        }
    )

    fun runCheck() {
        result = checker.check()
    }

    fun recheckWithPermissions() {
        val missingPermissions = checker.missingPermissionsForUnsuitableItems(result)
        if (missingPermissions.isNotEmpty()) {
            permissionLauncher.launch(missingPermissions)
        } else {
            runCheck()
        }
    }

    // S24+ 기준 비율을 유지하도록 현재 화면 크기에서 공통 스케일을 계산한다.
    val configuration = LocalConfiguration.current
    val widthScale = configuration.screenWidthDp / DEVICE_CHECK_BASE_WIDTH_DP
    val heightScale = configuration.screenHeightDp / DEVICE_CHECK_BASE_HEIGHT_DP
    val layoutScale = min(widthScale, heightScale).coerceIn(0.84f, 1.18f)

    // 페이지 전체 간격과 버튼 높이를 먼저 스케일링해 화면 크기가 바뀌어도 같은 밀도를 유지한다.
    val screenHorizontalPadding = (AppSpacing.xlPlus * layoutScale).coerceAtLeast(AppSpacing.lg)
    val screenVerticalPadding = (AppSpacing.lg * layoutScale).coerceAtLeast(AppSpacing.md)
    val sectionSpacing = (AppSpacing.lg * layoutScale).coerceAtLeast(AppSpacing.md)
    val buttonSpacing = (AppSpacing.sm * layoutScale).coerceAtLeast(AppSpacing.xs)
    val bottomSpacerHeight = (AppSpacing.giant * layoutScale).coerceAtLeast(AppSpacing.xlPlus)
    val actionButtonHeight = (58.dp * layoutScale).coerceAtLeast(52.dp)
    val topBarButtonSize = (AppSpacing.giant * layoutScale).coerceAtLeast(AppSpacing.xlPlus)

    LaunchedEffect(Unit) {
        if (!hasRequestedPermissions) {
            permissionLauncher.launch(deviceCheckPermissions())
        } else {
            runCheck()
        }
    }

    val currentResult = result
    val totalCount = currentResult?.items?.size ?: 5
    val suitableCount = currentResult?.items?.count {
        it.status == DeviceCheckStatus.Suitable
    } ?: 0
    val isComplete = currentResult?.isComplete == true

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = screenHorizontalPadding, vertical = screenVerticalPadding),
        verticalArrangement = Arrangement.spacedBy(sectionSpacing)
    ) {
        DeviceCheckTopBar(
            suitableCount = suitableCount,
            totalCount = totalCount,
            onBack = onBack,
            scale = layoutScale,
            buttonSize = topBarButtonSize
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(sectionSpacing)
        ) {
            if (isRegistering) {
                DeviceCheckCompleteNotice(
                    message = "시험 입장을 위한 기기 등록 중입니다.",
                    scale = layoutScale
                )
            }

            if (isSavingBatteryPrecheck) {
                DeviceCheckCompleteNotice(
                    message = "기기 상태를 저장 중입니다.",
                    scale = layoutScale
                )
            }

            if (errorMessage != null) {
                DeviceCheckErrorNotice(
                    message = errorMessage,
                    scale = layoutScale
                )
            }

            if (isComplete) {
                DeviceCheckCompleteNotice(scale = layoutScale)
            }

            currentResult?.items?.forEach { item ->
                DeviceCheckItemCard(item = item, scale = layoutScale)
            }

            Box(modifier = Modifier.height(bottomSpacerHeight))
        }

        if (isComplete) {
            Column(verticalArrangement = Arrangement.spacedBy(buttonSpacing)) {
                Button(
                    onClick = { currentResult.let(onCompleteClick) },
                    enabled = !isRegistering && !isSavingBatteryPrecheck,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(actionButtonHeight),
                    shape = RoundedCornerShape(AppRadius.md),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.successText,
                        disabledContainerColor = AppColors.controlBorder
                    )
                ) {
                    Text(
                        text = completeButtonText,
                        fontWeight = FontWeight.Bold,
                        style = AppTypographyTokens.bodyStrong.scaled(layoutScale)
                    )
                }

                OutlinedButton(
                    onClick = ::recheckWithPermissions,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(actionButtonHeight),
                    shape = RoundedCornerShape(AppRadius.md),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = AppColors.primary
                    )
                ) {
                    Text(
                        text = "다시 점검하기",
                        fontWeight = FontWeight.Bold,
                        style = AppTypographyTokens.bodyStrong.scaled(layoutScale)
                    )
                }

                if (errorMessage != null) {
                    OutlinedButton(
                        onClick = onRetryRegistration,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(actionButtonHeight),
                        shape = RoundedCornerShape(AppRadius.md),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = Color.White,
                            contentColor = AppColors.primary
                        )
                    ) {
                        Text(
                            text = "기기 등록 다시 시도",
                            fontWeight = FontWeight.Bold,
                            style = AppTypographyTokens.bodyStrong.scaled(layoutScale)
                        )
                    }
                }
            }
        } else {
            Button(
                onClick = ::runCheck,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(actionButtonHeight),
                shape = RoundedCornerShape(AppRadius.md),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.primary,
                    disabledContainerColor = AppColors.controlBorder
                )
            ) {
                Text(
                    text = "다시 점검하기",
                    fontWeight = FontWeight.Bold,
                    style = AppTypographyTokens.bodyStrong.scaled(layoutScale)
                )
            }
        }
    }
}

@Composable
private fun DeviceCheckTopBar(
    suitableCount: Int,
    totalCount: Int,
    onBack: () -> Unit,
    scale: Float,
    buttonSize: androidx.compose.ui.unit.Dp
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // 기기 상태 점검 화면도 공용 뒤로가기 아이콘을 사용해 다른 플로우와 모양을 통일한다.
        BackCircleButton(
            onClick = onBack,
            size = buttonSize,
        )

        Text(
            text = "기기 상태 점검",
            color = AppColors.textPrimary,
            style = AppTypographyTokens.screenTitle.scaled(scale),
            modifier = Modifier
                .weight(1f)
                .padding(start = (AppSpacing.lg * scale).coerceAtLeast(AppSpacing.md))
        )

        StatusCountChip(
            suitableCount = suitableCount,
            totalCount = totalCount,
            scale = scale
        )
    }
}

@Composable
private fun DeviceCheckCompleteNotice(
    message: String = "모든 점검이 완료되었습니다.",
    scale: Float
) {
    val noticePadding = (AppSpacing.md * scale).coerceAtLeast(AppSpacing.smMd)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.smMd))
            .background(AppColors.successContainer.copy(alpha = 0.45f))
            .padding(noticePadding)
    ) {
        Text(
            text = message,
            color = AppColors.successText,
            fontWeight = FontWeight.Bold,
            style = AppTypographyTokens.bodyMedium.scaled(scale)
        )
    }
}

@Composable
private fun DeviceCheckErrorNotice(
    message: String,
    scale: Float
) {
    val noticePadding = (AppSpacing.md * scale).coerceAtLeast(AppSpacing.smMd)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.smMd))
            .background(AppColors.errorContainer)
            .padding(noticePadding)
    ) {
        Text(
            text = message,
            color = AppColors.errorText,
            fontWeight = FontWeight.Bold,
            style = AppTypographyTokens.bodyMedium.scaled(scale)
        )
    }
}

@Composable
private fun DeviceCheckItemCard(
    item: DeviceCheckItem,
    scale: Float
) {
    val isSuitable = item.status == DeviceCheckStatus.Suitable
    // 카드 내부 간격과 텍스트도 같은 스케일을 따라가도록 묶어서 계산한다.
    val cardPadding = (AppSpacing.lg * scale).coerceAtLeast(AppSpacing.md)
    val cardSpacing = (AppSpacing.md * scale).coerceAtLeast(AppSpacing.smMd)
    val cardElevation = (3.dp * scale).coerceAtLeast(2.dp)

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppRadius.md),
        colors = CardDefaults.cardColors(containerColor = AppColors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = cardElevation)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(cardPadding),
            verticalArrangement = Arrangement.spacedBy(cardSpacing)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(cardSpacing),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    modifier = Modifier.weight(1f),
                    style = AppTypographyTokens.bodyStrong.scaled(scale),
                    color = AppColors.textPrimary
                )
                SuitabilityChip(isSuitable = isSuitable, scale = scale)
            }

            HorizontalDivider(color = AppColors.controlBorder.copy(alpha = 0.65f))

            Text(
                text = "현재 상태",
                style = AppTypographyTokens.caption.scaled(scale),
                color = AppColors.textSecondary
            )
            Text(
                text = item.summary,
                style = AppTypographyTokens.bodyMedium.scaled(scale),
                color = AppColors.textPrimary
            )
            Text(
                text = item.detail,
                style = AppTypographyTokens.bodySmall.scaled(scale),
                color = AppColors.textSecondary
            )
        }
    }
}

@Composable
private fun StatusCountChip(
    suitableCount: Int,
    totalCount: Int,
    scale: Float
) {
    val chipHorizontalPadding = (AppSpacing.md * scale).coerceAtLeast(AppSpacing.smMd)
    val chipVerticalPadding = (AppSpacing.sm * scale).coerceAtLeast(AppSpacing.xs)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(AppRadius.sm))
            .background(
                if (suitableCount == totalCount) {
                    AppColors.successContainer.copy(alpha = 0.55f)
                } else {
                    AppColors.primaryTint
                }
            )
            .padding(horizontal = chipHorizontalPadding, vertical = chipVerticalPadding)
    ) {
        Text(
            text = "$suitableCount/$totalCount",
            color = if (suitableCount == totalCount) AppColors.successText else AppColors.primary,
            fontWeight = FontWeight.Bold,
            style = AppTypographyTokens.bodySmall.scaled(scale)
        )
    }
}

@Composable
private fun SuitabilityChip(
    isSuitable: Boolean,
    scale: Float
) {
    val chipHorizontalPadding = (AppSpacing.md * scale).coerceAtLeast(AppSpacing.smMd)
    val chipVerticalPadding = (AppSpacing.sm * scale).coerceAtLeast(AppSpacing.xs)
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(AppRadius.sm))
            .background(if (isSuitable) AppColors.successContainer.copy(alpha = 0.6f) else AppColors.errorContainer)
            .padding(horizontal = chipHorizontalPadding, vertical = chipVerticalPadding)
    ) {
        Text(
            text = if (isSuitable) "적합" else "부적합",
            style = AppTypographyTokens.labelStrong.scaled(scale),
            color = if (isSuitable) AppColors.successText else AppColors.errorText
        )
    }
}

private fun deviceCheckPermissions(): Array<String> {
    return buildList {
        add(Manifest.permission.RECORD_AUDIO)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            add(Manifest.permission.BLUETOOTH_CONNECT)
        }
    }.toTypedArray()
}

@Preview(showBackground = true, backgroundColor = 0xFFFFFFFF, widthDp = 412)
@Composable
private fun DeviceCheckScreenPreview() {
    ANVITheme(dynamicColor = false) {
        DeviceCheckScreen()
    }
}

@Preview(
    name = "DeviceCheck S24",
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    widthDp = 360,
    heightDp = 780
)
@Composable
private fun DeviceCheckScreenS24Preview() {
    ANVITheme(dynamicColor = false) {
        DeviceCheckScreen()
    }
}

@Preview(
    name = "DeviceCheck S24+",
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    widthDp = 480,
    heightDp = 1040
)
@Composable
private fun DeviceCheckScreenS24PlusPreview() {
    ANVITheme(dynamicColor = false) {
        DeviceCheckScreen()
    }
}

@Preview(
    name = "DeviceCheck Large",
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    widthDp = 600,
    heightDp = 1280
)
@Composable
private fun DeviceCheckScreenLargePreview() {
    ANVITheme(dynamicColor = false) {
        DeviceCheckScreen()
    }
}

// lineHeight가 없는 스타일은 NaN이 될 수 있어, 지정된 값이 있을 때만 함께 스케일한다.
private fun TextStyle.scaled(scale: Float): TextStyle {
    val normalizedScale = scale.coerceIn(0.84f, 1.18f)
    val scaledFontSize = if (fontSize.value.isNaN()) fontSize else (fontSize.value * normalizedScale).sp
    val scaledLineHeight = if (lineHeight.value.isNaN()) lineHeight else (lineHeight.value * normalizedScale).sp
    return copy(fontSize = scaledFontSize, lineHeight = scaledLineHeight)
}



