package com.ssafy.anvi.feature.camerasetting.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar

@Composable
fun CameraSettingScreen(
    onHomeClick: () -> Unit,
    onCompletedHomeClick: () -> Unit,
    viewModel: CameraSettingViewModel = viewModel(),
) {
    DisposableEffect(Unit) {
        onDispose { viewModel.reset() }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
    ) {
        IdentityCameraPreview(
            modifier = Modifier.fillMaxSize(),
            onFrame = { _, _, _ -> },
        )

        Image(
            painter = painterResource(R.drawable.camera_setting_pose_overlay),
            contentDescription = "camera setting reference",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.90f),
        )

        Text(
            text = "응시자 상반신과 노트북 화면이 함께 보이도록 카메라 각도를 맞춘 뒤 완료를 눌러 주세요.",
            style = AppTypographyTokens.bodyStrong,
            color = AppColors.textInverse,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 92.dp)
                .graphicsLayer { rotationZ = 90f }
                .width(340.dp),
        )

        Button(
            onClick = onCompletedHomeClick,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 22.dp)
                .graphicsLayer { rotationZ = 90f },
        ) {
            Text("완료")
        }

        IdentityFlowTopBar(
            onBackClick = null,
            onHomeClick = onHomeClick,
            rotateButtons = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = AppSpacing.xlPlus),
        )
    }
}
