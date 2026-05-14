package com.ssafy.anvi.feature.identity.ui.face

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar

// 성공 화면의 하단 버튼은 동일한 클릭 콜백을 사용
// 진입 mode와 인증 결과에 따라 표시 문구만 다르게 주입
@Composable
fun FaceVerificationSuccessScreen(
    name: String,
    birthDate: String,
    isMatched: Boolean,
    actionButtonText: String,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(AppColors.surface),
    ) {
        IdentityFlowTopBar(
            onBackClick = onBackClick,
            onHomeClick = onHomeClick,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp),
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    start = AppSpacing.lg,
                    end = AppSpacing.lg,
                    top = 102.dp,
                    bottom = AppSpacing.lg,
                ),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
        ) {
            Text(
                text = "인증 결과",
                style = AppTypographyTokens.sectionTitle,
                color = AppColors.textPrimary,
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = if (isMatched) AppColors.identitySuccessHighlight else AppColors.errorContainer,
                        shape = RoundedCornerShape(AppRadius.identityStatus),
                    )
                    .padding(vertical = AppSpacing.xxxl, horizontal = AppSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                Text(
                    text = if (isMatched) "신원 확인 완료" else "신원 확인 실패",
                    style = AppTypographyTokens.bodyStrong,
                    color = if (isMatched) AppColors.successText else AppColors.errorText,
                )
                Text(
                    text = if (isMatched) {
                        "얼굴과 신분증 정보가 일치합니다."
                    } else {
                        "얼굴과 신분증 정보가 일치하지 않습니다."
                    },
                    style = AppTypographyTokens.bodySmall,
                    color = if (isMatched) AppColors.successText else AppColors.errorText,
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        color = AppColors.surface,
                        shape = RoundedCornerShape(AppRadius.xl),
                    )
                    .padding(vertical = AppSpacing.md, horizontal = AppSpacing.lg),
            ) {
                ResultRow(label = "이름", value = name)
                HorizontalDivider(color = AppColors.cardBorder)
                ResultRow(label = "생년월일", value = birthDate)
                HorizontalDivider(color = AppColors.cardBorder)
                ResultRow(label = "얼굴 인식 결과", value = if (isMatched) "일치" else "불일치")
            }

            Button(
                onClick = onHomeClick,
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = AppColors.primaryDark,
                    contentColor = AppColors.textInverse,
                ),
            ) {

                // 문구만 상위 라우트에서 결정하도록 해서 상황별 문구 변경
                Text(
                    text = actionButtonText,
                    style = AppTypographyTokens.bodyStrong,
                    modifier = Modifier.padding(vertical = AppSpacing.smPlus),
                )
            }
        }
    }
}

@Composable
private fun ResultRow(
    label: String,
    value: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.lg),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = label,
            style = AppTypographyTokens.bodySmall,
            color = AppColors.textSecondary,
        )
        Text(
            text = value,
            style = AppTypographyTokens.bodyMedium,
            color = AppColors.textPrimary,
        )
    }
}

private const val PHONE_6_1_INCH = "spec:width=1080px,height=2340px,dpi=422"

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "Face Success - Matched",
)
@Composable
private fun FaceVerificationSuccessMatchedPreview() {
    ANVITheme(dynamicColor = false) {
        FaceVerificationSuccessScreen(
            name = "박재서",
            birthDate = "1999-08-15",
            isMatched = true,
            actionButtonText = "다음 단계로",
            onBackClick = {},
            onHomeClick = {},
        )
    }
}

@Preview(
    showBackground = true,
    backgroundColor = 0xFFFFFFFF,
    device = PHONE_6_1_INCH,
    name = "Face Success - Mismatched",
)
@Composable
private fun FaceVerificationSuccessMismatchedPreview() {
    ANVITheme(dynamicColor = false) {
        FaceVerificationSuccessScreen(
            name = "박재서",
            birthDate = "1999-08-15",
            isMatched = false,
            actionButtonText = "다시 시도",
            onBackClick = {},
            onHomeClick = {},
        )
    }
}
