package com.ssafy.anvi.feature.monitoring.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.core.ai.AnviQueryGenerator
import com.ssafy.anvi.core.ai.FaceBlurEngine
import com.ssafy.anvi.core.ai.rotateToUpright
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.monitoring.data.DetectionResult
import com.ssafy.anvi.feature.monitoring.data.LocalFileEvidenceSink
import com.ssafy.anvi.feature.monitoring.data.ProctoringPipeline
import com.ssafy.anvi.feature.monitoring.ui.component.ProctoringDebugOverlay
import com.ssafy.anvi.feature.monitoring.vlm_test.VlmViewModel
import kotlinx.coroutines.launch

/**
 * 개발자가 ProctoringPipeline 전체 흐름을 수동으로 트리거해서 검증하는 테스트 화면.
 *
 * 흐름: 카메라 프리뷰 → "가짜 감지 트리거" → 임의 DetectionResult 로 pipeline.process →
 *      VLM 응답 + 비식별화 이미지 + 생성 JSON 미리보기 표시
 */
@Composable
fun ProctoringPipelineTestScreen(onBack: () -> Unit) {
    val context = LocalContext.current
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
    val scope = rememberCoroutineScope()

    var latestFrame by remember { mutableStateOf<Bitmap?>(null) }
    var latestRotation by remember { mutableStateOf(0) }
    var fakeClass by remember { mutableStateOf("cell phone") }

    LaunchedEffect(Unit) { vlmViewModel.initializeVlm() }

    DisposableEffect(blurEngine) {
        onDispose { blurEngine.close() }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // 상단: 카메라 프리뷰 + 디버그 오버레이
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp),
            ) {
                IdentityCameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    onFrame = { bm, rot, _ ->
                        latestFrame = bm
                        latestRotation = rot
                    },
                )
                ProctoringDebugOverlay(
                    state = pipelineState,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(8.dp),
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = if (vlmViewModel.isInitializing) "Gemma VLM 로딩 중..."
                    else if (vlmViewModel.vlmEngine.isReady) "VLM 준비 완료"
                    else "VLM 미초기화",
                    color = Color.White,
                    fontSize = 14.sp,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("cell phone", "book", "laptop").forEach { c ->
                        Button(
                            onClick = { fakeClass = c },
                            modifier = Modifier,
                        ) { Text(if (fakeClass == c) "✓ $c" else c) }
                    }
                }

                Button(
                    onClick = {
                        val frame = latestFrame ?: return@Button
                        val rot = latestRotation
                        scope.launch {
                            val upright = frame.rotateToUpright(rot)
                            val fakeDetection = DetectionResult(
                                xmin = 0.4f, ymin = 0.4f, xmax = 0.6f, ymax = 0.6f,
                                score = 0.85f,
                                classId = 0,
                                className = fakeClass,
                            )
                            pipeline.process(
                                frame = upright,
                                detection = fakeDetection,
                                gazeDirection = "정면 주시 (테스트)",
                            )
                        }
                    },
                    enabled = latestFrame != null && vlmViewModel.vlmEngine.isReady,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("가짜 감지 트리거 (현재 프레임 + ${fakeClass})")
                }

                pipelineState.lastEvidence?.let { ev ->
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("생성된 evidence", color = Color.White, fontSize = 14.sp)
                    val blurredBitmap = remember(ev.timestamp) {
                        BitmapFactory.decodeByteArray(ev.blurredImageJpeg, 0, ev.blurredImageJpeg.size)
                    }
                    if (blurredBitmap != null) {
                        Image(
                            bitmap = blurredBitmap.asImageBitmap(),
                            contentDescription = "비식별화 결과",
                            contentScale = ContentScale.FillWidth,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                    val j = ev.judgement
                    if (j != null) {
                        Text(
                            "VLM (${ev.vlmLatencyMs}ms): ${j.category} · ${j.title} (${j.confidence}% ${j.confidenceLabel})",
                            color = Color(0xFFFFD180),
                            fontSize = 12.sp,
                        )
                        Text(j.description, color = Color.White, fontSize = 12.sp)
                    } else {
                        Text(
                            "VLM (${ev.vlmLatencyMs}ms): JSON 파싱 실패",
                            color = Color(0xFFFF8A80),
                            fontSize = 12.sp,
                        )
                    }
                    Text("VLM 원문:", color = Color(0xFFCFCFCF), fontSize = 11.sp)
                    Text(ev.vlmRawResponse, color = Color(0xFFAAAAAA), fontSize = 11.sp)
                    Text("Blur: ${ev.blurLatencyMs}ms", color = Color(0xFFCFCFCF), fontSize = 11.sp)
                    Text("JSON 미리보기:", color = Color(0xFFCFCFCF), fontSize = 11.sp)
                    Text(
                        ev.toJson(blurredImageRef = "evidence_${ev.timestamp}.jpg"),
                        color = Color(0xFFAAAAAA),
                        fontSize = 10.sp,
                    )
                }

                if (pipelineState.stage != com.ssafy.anvi.feature.monitoring.data.Stage.IDLE) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CircularProgressIndicator(
                            modifier = Modifier.height(16.dp),
                            color = Color(0xFFFFB74D),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("  ${pipelineState.stage.name}", color = Color(0xFFFFB74D), fontSize = 12.sp)
                    }
                }
            }
        }

        Button(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp),
        ) { Text("뒤로") }
    }
}
