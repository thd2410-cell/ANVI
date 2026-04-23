package com.ssafy.anvi.feature.monitoring.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppElevation
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens

@Composable
fun ExamEndScreen(
    modifier: Modifier = Modifier,
    onHomeClick: () -> Unit
) {
    BackHandler(onBack = onHomeClick)

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = AppSpacing.xlPlus, vertical = AppSpacing.xxxl)
    ) {
        Text(
            text = "시험 종료",
            color = AppColors.textPrimary,
            style = AppTypographyTokens.screenTitle.copy(fontWeight = FontWeight.ExtraBold)
        )

        Spacer(modifier = Modifier.height(AppSpacing.section))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppRadius.xxl),
            colors = CardDefaults.cardColors(containerColor = AppColors.successContainer),
            elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.xxl)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = AppSpacing.section, horizontal = AppSpacing.xl)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
                ) {
                    Text(
                        text = "✓ 시험이 종료되었습니다",
                        color = AppColors.successText,
                        style = AppTypographyTokens.bodyStrong.copy(fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "응시 결과가 안전하게 저장되었습니다",
                        color = AppColors.successText,
                        style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal),
                        textAlign = TextAlign.Center
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(AppSpacing.section))

        Text(
            text = "부정행위 여부는 관리자 검토 후\n최종 확정됩니다.",
            color = AppColors.textPrimary,
            style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Normal),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(AppSpacing.huge))

        Button(
            onClick = onHomeClick,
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
                contentColor = AppColors.textInverse
            )
        ) {
            Text(
                text = "홈으로",
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}
