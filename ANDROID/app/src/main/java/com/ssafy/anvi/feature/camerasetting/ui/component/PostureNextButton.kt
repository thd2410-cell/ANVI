package com.ssafy.anvi.feature.camerasetting.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius

/**
 * 사전점검 카메라 세팅 화면의 "다음" 버튼.
 *
 * 모든 게이트 PASS + 3초 안정성 도달 시에만 활성화. 그 전에는 회색 비활성 상태.
 * 클릭 시 카메라 세팅 완료 콜백을 호출해 홈 화면 완료 상태가 갱신된다.
 */
@Composable
fun PostureNextButton(
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor = if (enabled) AppColors.primary else AppColors.controlFill
    val textColor = if (enabled) AppColors.textInverse else AppColors.textSecondary

    Box(
        modifier = modifier
            .background(backgroundColor, RoundedCornerShape(AppRadius.smMd))
            .then(
                if (enabled) Modifier.clickable(onClick = onClick) else Modifier,
            )
            .padding(horizontal = 18.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = "다음",
            color = textColor,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
        )
    }
}
