package com.ssafy.anvi.feature.devicecheck.presentation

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.core.device.DeviceCheckItem
import com.ssafy.anvi.core.device.DeviceCheckResult
import com.ssafy.anvi.core.device.DeviceCheckStatus
import com.ssafy.anvi.core.device.DeviceStatusChecker

@Composable
fun DeviceCheckScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit = {},
    onCompleteClick: () -> Unit = {}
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
            .padding(horizontal = AppSpacing.xlPlus, vertical = AppSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
    ) {
        DeviceCheckTopBar(
            suitableCount = suitableCount,
            totalCount = totalCount,
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg)
        ) {
            if (isComplete) {
                DeviceCheckCompleteNotice()
            }

            currentResult?.items?.forEach { item ->
                DeviceCheckItemCard(item = item)
            }

            Box(modifier = Modifier.height(AppSpacing.giant))
        }

        if (isComplete) {
            Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                Button(
                    onClick = onCompleteClick,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(AppRadius.md),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AppColors.successText,
                        disabledContainerColor = AppColors.controlBorder
                    )
                ) {
                    Text(
                        text = "✓ 점검 완료",
                        fontWeight = FontWeight.Bold
                    )
                }

                OutlinedButton(
                    onClick = ::runCheck,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                    shape = RoundedCornerShape(AppRadius.md),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = Color.White,
                        contentColor = AppColors.primary
                    )
                ) {
                    Text(
                        text = "다시 점검하기",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        } else {
            Button(
                onClick = ::runCheck,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
                shape = RoundedCornerShape(AppRadius.md),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.primary,
                    disabledContainerColor = AppColors.controlBorder
                )
            ) {
                Text(
                    text = "다시 점검하기",
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun DeviceCheckTopBar(
    suitableCount: Int,
    totalCount: Int,
    onBack: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(AppSize.backButtonSize)
                .clip(CircleShape)
                .background(Color.White)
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
            text = "기기 상태 점검",
            color = AppColors.textPrimary,
            style = AppTypographyTokens.screenTitle,
            modifier = Modifier
                .weight(1f)
                .padding(start = AppSpacing.lg)
        )

        StatusCountChip(
            suitableCount = suitableCount,
            totalCount = totalCount
        )
    }
}

@Composable
private fun DeviceCheckCompleteNotice() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(AppRadius.smMd))
            .background(AppColors.successContainer.copy(alpha = 0.45f))
            .padding(AppSpacing.md)
    ) {
        Text(
            text = "✓ 모든 점검이 완료되었습니다",
            color = AppColors.successText,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DeviceCheckItemCard(
    item: DeviceCheckItem
) {
    val isSuitable = item.status == DeviceCheckStatus.Suitable

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(AppRadius.md),
        colors = CardDefaults.cardColors(containerColor = AppColors.surface),
        elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = item.title,
                    modifier = Modifier.weight(1f),
                    style = AppTypographyTokens.bodyStrong,
                    color = AppColors.textPrimary
                )
                SuitabilityChip(isSuitable = isSuitable)
            }

            HorizontalDivider(color = AppColors.controlBorder.copy(alpha = 0.65f))

            Text(
                text = "현재 상태",
                style = AppTypographyTokens.caption,
                color = AppColors.textSecondary
            )
            Text(
                text = item.summary,
                style = AppTypographyTokens.bodyMedium,
                color = AppColors.textPrimary
            )
            Text(
                text = item.detail,
                style = AppTypographyTokens.bodySmall,
                color = AppColors.textSecondary
            )
        }
    }
}

@Composable
private fun StatusCountChip(
    suitableCount: Int,
    totalCount: Int
) {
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
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm)
    ) {
        Text(
            text = "$suitableCount/$totalCount",
            color = if (suitableCount == totalCount) AppColors.successText else AppColors.primary,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun SuitabilityChip(
    isSuitable: Boolean
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(AppRadius.sm))
            .background(if (isSuitable) AppColors.successContainer.copy(alpha = 0.6f) else AppColors.errorContainer)
            .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm)
    ) {
        Text(
            text = if (isSuitable) "적합" else "부적합",
            style = AppTypographyTokens.labelStrong,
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
