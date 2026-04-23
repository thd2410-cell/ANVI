package com.ssafy.anvi.feature.identity.presentation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.feature.identity.model.GuideStatus
import com.ssafy.anvi.feature.identity.model.IdentityUiState
import com.ssafy.anvi.feature.identity.presentation.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.presentation.component.IdentityFlowTopBar
import com.ssafy.anvi.feature.identity.presentation.component.VerificationFrame

@Composable
fun IdentityVerificationScreen(
    uiState: IdentityUiState,
    onBackClick: () -> Unit,
    onHomeClick: () -> Unit,
    onRefresh: () -> Unit,
    onShutterClick: () -> Unit,
    onRetakeClick: () -> Unit,
    onCaptureDone: () -> Unit,
    onSetGuideStatus: (GuideStatus) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        IdentityCameraPreview(modifier = Modifier.fillMaxSize())

        IdentityFlowTopBar(
            onBackClick = onBackClick,
            onHomeClick = onHomeClick,
            rotateButtons = true,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 26.dp),
        )

        VerificationFrame(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.78f),
        )

        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .padding(end = 28.dp)
                .graphicsLayer { rotationZ = 90f }
                .background(Color(0xCC1D1F24), RoundedCornerShape(10.dp))
                .width(280.dp)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            Text(
                text = uiState.guideText,
                color = Color.White,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Column(
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 88.dp, start = 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { onSetGuideStatus(GuideStatus.READY) }) { Text("가이드") }
                Button(onClick = { onSetGuideStatus(GuideStatus.DETECTING) }) { Text("판독중") }
                Button(onClick = { onSetGuideStatus(GuideStatus.NOT_FOUND) }) { Text("미감지") }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Button(onClick = { onSetGuideStatus(GuideStatus.TOO_FAR) }) { Text("멀어요") }
                Button(onClick = { onSetGuideStatus(GuideStatus.TOO_CLOSE) }) { Text("가까워요") }
                Button(onClick = { onSetGuideStatus(GuideStatus.TILTED) }) { Text("기울어짐") }
                Button(onClick = { onSetGuideStatus(GuideStatus.DARK) }) { Text("어두움") }
            }
        }

        Button(
            onClick = onCaptureDone,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp),
        ) {
            Text("다음 페이지")
        }
    }
}
