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
import androidx.compose.foundation.layout.*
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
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
    var isThreatActive by remember { mutableStateOf(false) }
    var threatStartTime by remember { mutableStateOf<Long?>(null) }
    var triggeredThreats by remember { mutableStateOf(setOf<String>()) }

    // 1. AI Engines Initializations
    val objectDetector = remember {
        ObjectDetector(context).apply {
            onDetections = { results ->
                detections = results
                val currentThreats = results.filter { it.className in listOf("cell phone", "book", "laptop") }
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
    val bitmapRef = remember { arrayOfNulls<android.graphics.Bitmap>(1) }
    val gazeDetector = remember { GazeDetector() }
    val identityAnalyzer = remember { FaceIdentityAnalyzer(context) }
    val faceEngine = remember {
        FaceAnalysisEngine(context).apply {
            onResult = { result ->
                currentGaze = gazeDetector.getGazeDirection(result)
                bitmapRef[0]?.let { bitmap ->
                    val isValid = identityAnalyzer.checkIdentity(bitmap, result)
                    if (isIdentityValid && !isValid) onIdentityMismatch?.invoke()
                    isIdentityValid = isValid
                }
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
                            bitmapRef[0] = bitmap
                            objectDetector.detect(bitmap, imageProxy.imageInfo.rotationDegrees)
                            faceEngine.analyze(bitmap, imageProxy.imageInfo.rotationDegrees, imageProxy.imageInfo.timestamp)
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
        // 카메라 프리뷰
        AndroidView(factory = { previewView }, modifier = Modifier.fillMaxSize())

        // 2. AI Drawing Layer (Canvas)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val isAlert = isThreatActive || !isIdentityValid

            // 화면 외곽 글로우 효과 (경고 시 빨간색)
            if (isAlert) {
                drawRect(
                    color = Color.Red.copy(alpha = 0.2f),
                    size = size
                )
            }

            drawIntoCanvas { canvas ->
                // 객체 감지 박스 (코너 포인트만 그려서 세련되게 표현)
                detections.forEach { d ->
                    val (top, left, bottom, right) = listOf(d.ymin * h, d.xmin * w, d.ymax * h, d.xmax * w)
                    val boxColor = if (d.className in listOf("cell phone", "book", "laptop")) Color.Red else Color.White.copy(0.6f)
                    val cornerLen = 30f
                    val strokeW = 6f

                    // Corners only
                    // Top-Left
                    drawLine(boxColor, Offset(left, top), Offset(left + cornerLen, top), strokeW)
                    drawLine(boxColor, Offset(left, top), Offset(left, top + cornerLen), strokeW)
                    // Top-Right
                    drawLine(boxColor, Offset(right, top), Offset(right - cornerLen, top), strokeW)
                    drawLine(boxColor, Offset(right, top), Offset(right, top + cornerLen), strokeW)
                    // Bottom-Left
                    drawLine(boxColor, Offset(left, bottom), Offset(left + cornerLen, bottom), strokeW)
                    drawLine(boxColor, Offset(left, bottom), Offset(left, bottom - cornerLen), strokeW)
                    // Bottom-Right
                    drawLine(boxColor, Offset(right, bottom), Offset(right - cornerLen, bottom), strokeW)
                    drawLine(boxColor, Offset(right, bottom), Offset(right, bottom - cornerLen), strokeW)

                    // Label (Minimalistic)
                    val labelText = d.className.uppercase()
                    val paint = android.graphics.Paint().apply {
                        color = android.graphics.Color.WHITE
                        textSize = 36f
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.SANS_SERIF
                    }
                    canvas.nativeCanvas.drawText(labelText, left + 10f, top - 15f, paint)
                }
            }
        }

        // 3. UI Overlay Components (Glassmorphism & Clean Layout)
        
        // 상단 시스템 상태 & 알림 영역
        Column(modifier = Modifier.fillMaxWidth().padding(16.dp).align(Alignment.TopCenter)) {
            // 경고 배너
            val bannerText = when {
                isThreatActive -> "⚠️ 금지 물품 감지됨"
                !isIdentityValid -> "⚠️ 본인 확인 실패"
                else -> null
            }
            
            if (bannerText != null) {
                Surface(
                    color = Color.Red.copy(0.85f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) {
                    Text(
                        text = bannerText,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(12.dp).align(Alignment.CenterHorizontally)
                    )
                }
            }

            // 실시간 상태 행 (시선, AI 활성화 표시 등)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 시선 인디케이터 (Glass 스타일)
                Surface(
                    color = Color.Black.copy(alpha = 0.5f),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.wrapContentSize()
                ) {
                    Text(
                        text = "👀 $currentGaze",
                        color = Color.White,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }

                // AI 가동 중 표시 (녹색 깜빡임 효과 등 가능)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(modifier = Modifier.size(8.dp).background(Color.Green, RoundedCornerShape(4.dp)))
                    Spacer(Modifier.width(6.dp))
                    Text("AI MONITORING", color = Color.Green, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // 하단 컨트롤 영역
        Row(
            modifier = Modifier.fillMaxWidth().align(Alignment.BottomCenter).padding(24.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            // 버튼들 스타일 개선
            FilledTonalButton(
                onClick = { identityAnalyzer.reset() },
                colors = ButtonDefaults.filledTonalButtonColors(containerColor = Color.White.copy(0.2f), contentColor = Color.White),
                shape = RoundedCornerShape(12.dp)
            ) {
                Text("신원 초기화", fontSize = 12.sp)
            }

            IconButton(
                onClick = { lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) CameraSelector.LENS_FACING_BACK else CameraSelector.LENS_FACING_FRONT },
                modifier = Modifier.background(Color.White.copy(0.2f), RoundedCornerShape(24.dp))
            ) {
                Icon(
                    imageVector = Icons.Default.Refresh,
                    contentDescription = "카메라 전환",
                    tint = Color.White
                )
            }
        }
    }
}
