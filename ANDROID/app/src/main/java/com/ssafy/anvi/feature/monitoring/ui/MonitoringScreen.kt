package com.ssafy.anvi.feature.monitoring.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.core.ai.AnviQueryGenerator
import com.ssafy.anvi.core.ai.FaceBlurEngine
import com.ssafy.anvi.feature.monitoring.data.LocalFileEvidenceSink
import com.ssafy.anvi.feature.monitoring.data.ProctoringPipeline
import com.ssafy.anvi.feature.monitoring.ui.component.ProctoringDebugOverlay
import com.ssafy.anvi.feature.monitoring.vlm_test.VlmViewModel
import kotlinx.coroutines.launch

@Composable
fun MonitoringScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCameraPermission = granted
        }
    )

    val vlmViewModel: VlmViewModel = viewModel()
    val queryGenerator = remember { AnviQueryGenerator() }
    val blurEngine = remember { FaceBlurEngine(context) }
    val sink = remember { LocalFileEvidenceSink(context) }
    val pipeline = remember(vlmViewModel) {
        ProctoringPipeline(
            vlmEngine = vlmViewModel.vlmEngine,
            queryGenerator = queryGenerator,
            blurEngine = blurEngine,
            sink = sink,
        )
    }
    val pipelineState by pipeline.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
        // 진입 즉시 백그라운드에서 VLM (~2.5GB Gemma) GPU 로딩 시작
        vlmViewModel.initializeVlm()
    }

    DisposableEffect(blurEngine) {
        onDispose { blurEngine.close() }
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                onCheatingDetected = { frame, detection, gaze ->
                    // VLM 초기화 안 됐거나 파이프라인 진행 중이면 거절 (다음 프레임 재시도)
                    if (!vlmViewModel.vlmEngine.isReady) return@CameraPreview false
                    if (pipelineState.stage != com.ssafy.anvi.feature.monitoring.data.Stage.IDLE) return@CameraPreview false

                    coroutineScope.launch {
                        pipeline.process(
                            frame = frame,
                            detection = detection,
                            gazeDirection = gaze,
                        )
                    }
                    true
                }
            )

            Text(
                text = if (vlmViewModel.isInitializing) "Gemma VLM 로딩 중..." else "Monitoring Active",
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                color = Color.White
            )

            ProctoringDebugOverlay(
                state = pipelineState,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 36.dp, start = 8.dp, end = 8.dp),
            )

            // 마지막 evidence 의 VLM 응답 전체를 하단에 표시 (디버깅용)
            pipelineState.lastEvidence?.let { ev ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth()
                        .background(Color(0xCC000000))
                        .padding(16.dp)
                ) {
                    val j = ev.judgement
                    val header = if (j != null) {
                        "📝 ${j.category} · ${j.title} (${j.confidence}% ${j.confidenceLabel})\n${j.description}"
                    } else {
                        "⚠️ JSON 파싱 실패 — 원문:\n${ev.vlmRawResponse}"
                    }
                    Text(
                        text = header,
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }

        } else {
            Button(
                onClick = { launcher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(text = "Camera Permission Required")
            }
        }
    }
}
