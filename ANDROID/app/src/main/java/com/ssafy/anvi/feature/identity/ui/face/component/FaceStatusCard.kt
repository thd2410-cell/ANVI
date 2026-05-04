package com.ssafy.anvi.feature.identity.ui.face.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.identity.model.FaceVerificationStatus

@Composable
fun FaceStatusCard(
    status: FaceVerificationStatus,
    modifier: Modifier = Modifier,
) {
    val containerColor = when (status) {
        FaceVerificationStatus.READY -> AppColors.controlFill
        FaceVerificationStatus.ANALYZING -> AppColors.controlFill
        FaceVerificationStatus.MISMATCH -> AppColors.errorContainer
    }
    val textColor = when (status) {
        FaceVerificationStatus.READY -> AppColors.textInverse
        FaceVerificationStatus.ANALYZING -> AppColors.textInverse
        FaceVerificationStatus.MISMATCH -> AppColors.errorText
    }
    val title = when (status) {
        FaceVerificationStatus.READY -> "얼굴을 촬영해주세요"
        FaceVerificationStatus.ANALYZING -> "본인 여부를 확인 중"
        FaceVerificationStatus.MISMATCH -> "신원 확인 불가"
    }
    val body = when (status) {
        FaceVerificationStatus.READY -> "촬영 버튼을 눌러 본인 여부를 확인합니다"
        FaceVerificationStatus.ANALYZING -> "정면을 또렷하게 비춰 주세요"
        FaceVerificationStatus.MISMATCH -> "얼굴과 신분증 정보가 일치하지 않습니다"
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                color = containerColor,
                shape = RoundedCornerShape(AppRadius.identityStatus),
            )
            .padding(vertical = AppSpacing.xxl, horizontal = AppSpacing.xlPlus),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        Text(
            text = title,
            style = AppTypographyTokens.bodyStrong,
            color = textColor,
        )
        Text(
            text = body,
            style = AppTypographyTokens.bodySmall,
            color = textColor,
        )
    }
}
