package com.ssafy.anvi.feature.monitoring.presentation

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import java.util.concurrent.Executors
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.background
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.core.content.ContextCompat
import androidx.camera.core.ImageAnalysis
import androidx.compose.runtime.mutableStateOf
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector
import com.ssafy.anvi.feature.monitoring.data.DetectionResult
import com.ssafy.anvi.core.ai.*

private const val TAG = "CameraPreview"

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onCheatingDetected: ((DetectionResult, String) -> Boolean)? = null,
    onIdentityMismatch: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var detections by remember { mutableStateOf(emptyList<DetectionResult>()) }
    
    var currentGaze by remember { mutableStateOf("분석 중...") }
    var isIdentityValid by remember { mutableStateOf(true) }
    
    var threatStartTime by remember { mutableStateOf<Long?>(null) }
    var isThreatActive by remember { mutableStateOf(false) }
    var triggeredThreats by remember { mutableStateOf(setOf<String>()) }

    // 1. 객체 탐지 엔진 (YOLO)
    val objectDetector = remember {
        ObjectDetector(context).apply {
            onDetections = { results ->
                detections = results
                val currentThreats = results.filter { it.className == "cell phone" || it.className == "book" || it.className == "laptop" }
                if (currentThreats.isNotEmpty()) {
                    if (threatStartTime == null) threatStartTime = System.currentTimeMillis()
                    else if (System.currentTimeMillis() - threatStartTime!! >= 500L) {
                        isThreatActive = true
                        val newThreats = currentThreats.map { it.className }.toSet() - triggeredThreats
                        if (newThreats.isNotEmpty()) {
                            val target = currentThreats.first { it.className == newThreats.first() }
                            if (onCheatingDetected?.invoke(target, currentGaze) == true) {
                                triggeredThreats = triggeredThreats + target.className
                            }
                        }
                    }
                } else {
                    threatStartTime = null
                    isThreatActive = false
                    triggeredThreats = emptySet()
                }
            }
        }
    }

    // 2. 통합 안면 분석 모듈
    val gazeDetector = remember { GazeDetector() }
    val identityAnalyzer = remember { FaceIdentityAnalyzer() }
    val faceEngine = remember {
        FaceAnalysisEngine(context).apply {
            onResult = { result ->
                currentGaze = gazeDetector.getGazeDirection(result)
                val isValid = identityAnalyzer.checkIdentity(result)
                if (isIdentityValid && !isValid) onIdentityMismatch?.invoke()
                isIdentityValid = isValid
            }
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }

    DisposableEffect(Unit) {
        onDispose {
            objectDetector.close()
            faceEngine.close()
        }
    }

    val previewView = remember { PreviewView(context).apply { implementationMode = PreviewView.ImplementationMode.COMPATIBLE } }

    DisposableEffect(lifecycleOwner, lensFacing) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also { it.setSurfaceProvider(previewView.surfaceProvider) }
                val cameraExecutor = Executors.newSingleThreadExecutor()
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor) { imageProxy ->
                            val bitmap = imageProxy.toBitmap()
                            objectDetector.detect(bitmap, imageProxy.imageInfo.rotationDegrees)
                            faceEngine.analyze(bitmap, imageProxy.imageInfo.timestamp)
                            imageProxy.close()
                        }
                    }
                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(lifecycleOwner, CameraSelector.Builder().requireLensFacing(lensFacing).build(), preview, imageAnalysis)
            } catch (e: Exception) { Log.e(TAG, "Camera Binding Error", e) }
        }, ContextCompat.getMainExecutor(context))
        onDispose { try { ProcessCameraProvider.getInstance(context).get().unbindAll() } catch (e: Exception) {} }
    }

    Box(modifier = modifier) {
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // 상태 표시 테두리 (위험 상태일 때 빨간색)
            drawRect(color = if (isThreatActive || !isIdentityValid) Color.Red else Color.Green,
                style = Stroke(width = 15f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(40f, 20f), 0f)))

            drawIntoCanvas { canvas ->
                // AI 상태 텍스트
                val indicatorPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.GREEN
                    textSize = 50f
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                canvas.nativeCanvas.drawText("AI Monitoring Active", 50f, h - 100f, indicatorPaint)

                // 객체 바운딩 박스 및 라벨
                detections.forEach { d ->
                    val (top, left, bottom, right) = listOf(d.ymin * h, d.xmin * w, d.ymax * h, d.xmax * w)
                    val boxColor = Color(0xFFFF1493)
                    drawRect(color = boxColor, topLeft = Offset(left, top), size = Size(right - left, bottom - top), style = Stroke(width = 8f))
                    
                    // 라벨 렌더링
                    val textStr = "${d.className} ${(d.score * 100).toInt()}%"
                    val textPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = 45f
                        isAntiAlias = true
                    }
                    val bgPaint = android.graphics.Paint().apply { color = android.graphics.Color.parseColor("#FF1493") }
                    val textWidth = textPaint.measureText(textStr)
                    val textHeight = textPaint.descent() - textPaint.ascent()
                    
                    canvas.nativeCanvas.drawRect(left, top - textHeight - 10f, left + textWidth + 20f, top, bgPaint)
                    canvas.nativeCanvas.drawText(textStr, left + 10f, top - 10f, textPaint)
                }
            }
        }

        // 상단 경고 배너 (우선순위: 객체 감지 > 신원 확인)
        val bannerText = when {
            isThreatActive -> "⚠️ 부정행위 금지 물품 감지됨 ⚠️"
            !isIdentityValid -> "⚠️ 본인 확인 실패 (대리 시험 의심) ⚠️"
            else -> null
        }
        
        if (bannerText != null) {
            Box(modifier = Modifier.fillMaxWidth().background(Color.Red.copy(0.8f)).padding(16.dp).align(Alignment.TopCenter)) {
                Text(text = bannerText, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 20.sp, modifier = Modifier.align(Alignment.Center))
            }
        }

        // 시선 정보 표시 (좌측 하단)
        Box(modifier = Modifier.align(Alignment.BottomStart).padding(start = 16.dp, bottom = 100.dp).background(Color.Black.copy(0.5f)).padding(8.dp)) {
            Text(text = "👀 $currentGaze", color = Color.White, fontSize = 16.sp)
        }

        Button(onClick = { lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT },
            modifier = Modifier.align(Alignment.BottomEnd).padding(24.dp)) { Text("카메라 전환") }
            
        Button(onClick = { identityAnalyzer.reset() },
            modifier = Modifier.align(Alignment.TopEnd).padding(24.dp).padding(top = 100.dp)) { Text("신원 초기화") }
    }
}
