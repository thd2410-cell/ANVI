package com.ssafy.anvi.feature.entry.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import com.ssafy.anvi.feature.entry.util.AccessUrlParser

@Composable
fun UrlDirectInputScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onConnectClick: (String) -> Unit = {},
    showMockEntryButton: Boolean = false,
    onMockEntryClick: () -> Unit = {},
    onQrRegistrationClick: () -> Unit = {}
) {
    BackHandler(onBack = onBack)

    var url by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = AppSpacing.xlPlus, vertical = AppSpacing.lg)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // URL 직접 입력 화면도 공용 뒤로가기 아이콘을 사용한다.
            BackCircleButton(
                onClick = onBack,
            )

            Text(
                text = "URL 직접 입력",
                color = AppColors.textPrimary,
                style = AppTypographyTokens.screenTitle,
                modifier = Modifier.padding(start = AppSpacing.lg)
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.section))

        Text(
            text = "접속할 URL을 입력해 주세요",
            color = AppColors.textPrimary,
            style = AppTypographyTokens.sectionTitle
        )
        Spacer(modifier = Modifier.height(AppSpacing.md))
        Text(
            text = "시험 관리자에게 안내받은 접속 주소를",
            color = AppColors.textSecondary,
            style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal)
        )
        Text(
            text = "정확하게 입력해 주세요",
            color = AppColors.textSecondary,
            style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal)
        )

        Spacer(modifier = Modifier.height(AppSpacing.xxxl))

        OutlinedTextField(
            value = url,
            onValueChange = { url = it },
            modifier = Modifier.fillMaxWidth(),
            placeholder = {
                Text(
                    text = "https://example.com",
                    color = AppColors.textSecondary.copy(alpha = 0.75f),
                    style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal)
                )
            },
            trailingIcon = {
                if (url.isNotEmpty()) {
                    Box(
                        modifier = Modifier
                            .size(AppSpacing.xxl)
                            .background(AppColors.controlBorder, CircleShape)
                            .clickable { url = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "X",
                            color = Color.White,
                            style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            },
            singleLine = true,
            shape = RoundedCornerShape(AppRadius.xlg),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = AppColors.controlBorder,
                unfocusedBorderColor = AppColors.controlBorder
            )
        )

        Spacer(modifier = Modifier.height(AppSpacing.md))
        Text(
            text = "URL은 http:// 또는 https:// 로 시작해야 합니다.",
            color = AppColors.textSecondary,
            style = AppTypographyTokens.bodySmall
        )

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                AccessUrlParser.parse(url)
                    .onSuccess { accessUrl ->
                        errorMessage = null
                        onConnectClick(accessUrl)
                    }
                    .onFailure { throwable ->
                        errorMessage = throwable.message
                    }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(AppSize.buttonHeight),
            shape = RoundedCornerShape(AppRadius.mdLg),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = AppElevation.xl,
                pressedElevation = AppElevation.md
            ),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
        ) {
            Text(
                text = "접속하기",
                color = AppColors.textInverse,
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        if (errorMessage != null) {
            Spacer(modifier = Modifier.height(AppSpacing.md))
            Text(
                text = errorMessage.orEmpty(),
                color = Color(0xFFD32F2F),
                style = AppTypographyTokens.bodySmall
            )
        }

        if (showMockEntryButton) {
            Button(
                onClick = onMockEntryClick,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppSpacing.lg)
                    .height(AppSize.buttonHeight),
                shape = RoundedCornerShape(AppRadius.mdLg),
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = AppElevation.none,
                    pressedElevation = AppElevation.none
                ),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF2B2F36),
                    contentColor = AppColors.textInverse
                )
            ) {
                Text(
                    text = "테스트용 진입",
                    style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }

        OutlinedButton(
            onClick = onQrRegistrationClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AppSpacing.lg)
                .height(AppSize.buttonHeight),
            shape = RoundedCornerShape(AppRadius.mdLg),
            border = BorderStroke(AppStroke.thin, AppColors.controlBorder),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = AppColors.textPrimary
            )
        ) {
            Text(
                text = "QR 코드로 등록하기",
                style = AppTypographyTokens.bodyMedium
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.xl))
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
                text = "문의하기",
                color = AppColors.textSecondary,
                style = AppTypographyTokens.bodySmall.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}



