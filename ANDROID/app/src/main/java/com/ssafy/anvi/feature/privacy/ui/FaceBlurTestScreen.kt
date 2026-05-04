package com.ssafy.anvi.feature.privacy.ui

import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.ai.FaceBlurEngine
import com.ssafy.anvi.core.ai.rotateToUpright
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import kotlinx.coroutines.launch

/**
 * FaceBlurEngine 의 동작을 시각으로 확인하기 위한 테스트 화면.
 *
 * 흐름: 카메라 프리뷰 → "촬영" → 캡처된 프레임에 blurFaces() 호출 → 원본 vs 결과 비교.
 * extraPersonBoxes 없이 호출하므로 모든 얼굴이 픽셀화되어 보여야 정상.
 */
@Composable
fun FaceBlurTestScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val engine = remember { FaceBlurEngine(context) }
    DisposableEffect(Unit) {
        onDispose { engine.close() }
    }

    var latestFrame by remember { mutableStateOf<Bitmap?>(null) }
    var latestRotation by remember { mutableStateOf(0) }
    var captured by remember { mutableStateOf<Bitmap?>(null) }
    var blurred by remember { mutableStateOf<Bitmap?>(null) }
    var isProcessing by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (blurred == null) {
            CapturePhase(
                onFrame = { bm, rot, _ ->
                    latestFrame = bm
                    latestRotation = rot
                },
                isProcessing = isProcessing,
                onCapture = {
                    val bm = latestFrame ?: return@CapturePhase
                    val rot = latestRotation
                    isProcessing = true
                    scope.launch {
                        val upright = bm.rotateToUpright(rot)
                        captured = upright
                        blurred = engine.blurFaces(upright)
                        isProcessing = false
                    }
                },
                onBack = onBack,
            )
        } else {
            ResultPhase(
                original = captured!!,
                blurred = blurred!!,
                onRetake = {
                    captured = null
                    blurred = null
                },
                onBack = onBack,
            )
        }
    }
}

@Composable
private fun CapturePhase(
    onFrame: (Bitmap, Int, Long) -> Unit,
    isProcessing: Boolean,
    onCapture: () -> Unit,
    onBack: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        IdentityCameraPreview(
            modifier = Modifier.fillMaxSize(),
            onFrame = onFrame,
        )
        Button(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(16.dp),
        ) { Text("뒤로") }

        Button(
            onClick = onCapture,
            enabled = !isProcessing,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 36.dp),
        ) {
            if (isProcessing) {
                CircularProgressIndicator(
                    modifier = Modifier.height(20.dp),
                    color = Color.White,
                    strokeWidth = 2.dp,
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("처리 중")
            } else {
                Text("촬영")
            }
        }
    }
}

@Composable
private fun ResultPhase(
    original: Bitmap,
    blurred: Bitmap,
    onRetake: () -> Unit,
    onBack: () -> Unit,
) {
    val scroll = rememberScrollState()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("원본", color = Color.White)
        Image(
            bitmap = original.asImageBitmap(),
            contentDescription = "원본",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth(),
        )
        Text("비식별화 결과 (얼굴 픽셀화)", color = Color.White)
        Image(
            bitmap = blurred.asImageBitmap(),
            contentDescription = "비식별화",
            contentScale = ContentScale.FillWidth,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(8.dp))
        Button(onClick = onRetake, modifier = Modifier.fillMaxWidth()) {
            Text("다시 촬영")
        }
        Button(onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("테스트 화면 종료")
        }
    }
}
