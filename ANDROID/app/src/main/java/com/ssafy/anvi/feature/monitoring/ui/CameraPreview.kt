package com.ssafy.anvi.feature.monitoring.ui

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.graphics.Bitmap
import com.ssafy.anvi.core.ai.FaceAnalysisEngine
import com.ssafy.anvi.core.ai.GazeDetector
import com.ssafy.anvi.feature.monitoring.data.DetectionResult
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector
import java.util.concurrent.Executors

private const val TAG = "CameraPreview"

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onCheatingDetected: ((Bitmap, DetectionResult, String) -> Boolean)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var detections by remember { mutableStateOf(emptyList<DetectionResult>()) }
    var currentGaze by remember { mutableStateOf("분석 중...") }
    var threatStartTime by remember { mutableStateOf<Long?>(null) }
    var isThreatActive by remember { mutableStateOf(false) }
    var triggeredThreats by remember { mutableStateOf(setOf<String>()) }

    // 분석기 스레드에서 가장 최근 frame 을 onDetections 콜백이 읽을 수 있도록 보관
    val latestFrameHolder = remember { arrayOfNulls<Bitmap>(1) }

    val objectDetector = remember {
        ObjectDetector(context).apply {
            onDetections = { results ->
                detections = results

                val currentThreats = results.filter {
                    it.className == "cell phone" || it.className == "book" || it.className == "laptop"
                }

                if (currentThreats.isNotEmpty()) {
                    if (threatStartTime == null) {
                        threatStartTime = System.currentTimeMillis()
                    } else if (System.currentTimeMillis() - threatStartTime!! >= 500L) {
                        isThreatActive = true

                        val currentThreatClasses = currentThreats.map { it.className }.toSet()
                        val newThreatClasses = currentThreatClasses - triggeredThreats

                        if (newThreatClasses.isNotEmpty()) {
                            val targetClass = newThreatClasses.first()
                            val targetResult = currentThreats.first { it.className == targetClass }
                            val frame = latestFrameHolder[0]
                            val isAccepted = if (frame != null && onCheatingDetected != null) {
                                onCheatingDetected.invoke(frame, targetResult, currentGaze)
                            } else false
                            if (isAccepted) {
                                triggeredThreats = triggeredThreats + targetClass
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

    val gazeDetector = remember { GazeDetector() }
    val faceEngine = remember {
        FaceAnalysisEngine(context).apply {
            onResult = { result ->
                currentGaze = gazeDetector.getGazeDirection(result)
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

    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    DisposableEffect(lifecycleOwner, lensFacing) {
        val cameraProviderFuture = ProcessCameraProvider.getInstance(context)

        cameraProviderFuture.addListener({
            try {
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }

                val cameraExecutor = Executors.newSingleThreadExecutor()
                val imageAnalysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also {
                        it.setAnalyzer(cameraExecutor) { imageProxy ->
                            val bitmap = imageProxy.toBitmap()
                            val rotationDegrees = imageProxy.imageInfo.rotationDegrees
                            val timestamp = imageProxy.imageInfo.timestamp

                            // onDetections 가 직후 동기 발화하므로 그 시점에 사용할 frame 보관
                            latestFrameHolder[0] = bitmap
                            objectDetector.detect(bitmap, rotationDegrees)
                            faceEngine.analyze(bitmap, rotationDegrees, timestamp)

                            imageProxy.close()
                        }
                    }

                val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )
                Log.d(TAG, "카메라 바인딩 성공! 방향: $lensFacing")
            } catch (e: Exception) {
                Log.e(TAG, "카메라 바인딩 실패", e)
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                ProcessCameraProvider.getInstance(context).get().unbindAll()
                Log.d(TAG, "카메라 해제 완료")
            } catch (e: Exception) {
                Log.e(TAG, "카메라 정리 실패", e)
            }
        }
    }

    Box(modifier = modifier) {
        AndroidView(
            factory = { previewView },
            modifier = Modifier.matchParentSize()
        )

        Canvas(modifier = Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height

            drawRect(
                color = Color.Red,
                style = Stroke(
                    width = 15f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(40f, 20f), 0f)
                )
            )

            drawIntoCanvas { canvas ->
                val indicatorPaint = android.graphics.Paint().apply {
                    color = android.graphics.Color.GREEN
                    textSize = 60f
                    isAntiAlias = true
                    typeface = android.graphics.Typeface.DEFAULT_BOLD
                }
                val indicatorText = "AI 판독 중"
                val textWidth = indicatorPaint.measureText(indicatorText)
                val paddingTop = 120f
                val paddingRt = 50f
                val circleRadius = 20f

                canvas.nativeCanvas.drawCircle(
                    w - paddingRt - textWidth - circleRadius * 2 - 20f,
                    paddingTop - 20f,
                    circleRadius,
                    android.graphics.Paint().apply { color = android.graphics.Color.GREEN }
                )
                canvas.nativeCanvas.drawText(
                    indicatorText,
                    w - paddingRt - textWidth,
                    paddingTop,
                    indicatorPaint
                )

                detections.forEach { d ->
                    val top = d.ymin * h
                    val left = d.xmin * w
                    val bottom = d.ymax * h
                    val right = d.xmax * w

                    val boxColor = Color(0xFFFF1493)

                    drawRect(
                        color = boxColor,
                        topLeft = Offset(left, top),
                        size = Size(right - left, bottom - top),
                        style = Stroke(width = 10f)
                    )

                    val textStr = "${d.className.replaceFirstChar { it.uppercase() }} ${(d.score * 100).toInt()} %"

                    val textPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.BLACK
                        textSize = 60f
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    val bgPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#FF1493")
                    }

                    val boxTextWidth = textPaint.measureText(textStr)
                    val textHeight = textPaint.descent() - textPaint.ascent()

                    val textY = if (top - textHeight - 20f < 0f) top + textHeight + 20f else top - 10f
                    val textX = left

                    canvas.nativeCanvas.drawRect(
                        textX,
                        textY + textPaint.ascent() - 15f,
                        textX + boxTextWidth + 30f,
                        textY + textPaint.descent() + 15f,
                        bgPaint
                    )

                    canvas.nativeCanvas.drawText(
                        textStr,
                        textX + 15f,
                        textY,
                        textPaint
                    )
                }
            }
        }

        Button(
            onClick = {
                lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                    CameraSelector.LENS_FACING_BACK
                } else {
                    CameraSelector.LENS_FACING_FRONT
                }
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(24.dp)
        ) {
            Text("카메라 전환")
        }

        if (isThreatActive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCCFF0000))
                    .padding(vertical = 32.dp, horizontal = 16.dp)
                    .align(Alignment.TopCenter),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⚠️ 부정행위 금지 물품 감지됨 ⚠️",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 24.sp
                )
            }
        }

        Text(
            text = "👀 $currentGaze",
            color = Color.White,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(top = 40.dp, start = 16.dp),
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
