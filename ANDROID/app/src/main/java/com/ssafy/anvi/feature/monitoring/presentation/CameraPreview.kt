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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxWidth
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
import com.ssafy.anvi.core.ai.GazeDetector

private const val TAG = "CameraPreview"

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onCheatingDetected: ((DetectionResult, String) -> Boolean)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var detections by remember { mutableStateOf(emptyList<DetectionResult>()) }
    var currentGaze by remember { mutableStateOf("분석 중...") }
    var threatStartTime by remember { mutableStateOf<Long?>(null) }
    var isThreatActive by remember { mutableStateOf(false) }
    var triggeredThreats by remember { mutableStateOf(setOf<String>()) }

    val objectDetector = remember<ObjectDetector> { 
        ObjectDetector(context).apply {
            onDetections = { results ->
                detections = results
                
                // 부정행위 타겟 클래스 확인 (현재 멘토님 모델 기준)
                val currentThreats = results.filter { it.className == "cell phone" || it.className == "book" || it.className == "laptop" }
                val hasThreat = currentThreats.isNotEmpty()
                
                if (hasThreat) {
                    if (threatStartTime == null) {
                        // 최초 발견 시점 기록
                        threatStartTime = System.currentTimeMillis()
                    } else if (System.currentTimeMillis() - threatStartTime!! >= 500L) {
                        // 0.5초 이상 연속 감지 시 적발 상태로 전환
                        isThreatActive = true
                        
                        // 현재 화면에 있는 위협 중 아직 VLM을 안 태운(신규) 위협들만 추출
                        val currentThreatClasses = currentThreats.map { it.className }.toSet()
                        val newThreatClasses = currentThreatClasses - triggeredThreats
                        
                        if (newThreatClasses.isNotEmpty()) {
                            // 새 위협 중 첫 번째 항목 선택
                            val targetClass = newThreatClasses.first()
                            val targetResult = currentThreats.first { it.className == targetClass }
                            
                            // VLM 엔진에 요청을 던져보고 수락되었는지(true) 확인 (현재 시선 정보 포함)
                            val isAccepted = onCheatingDetected?.invoke(targetResult, currentGaze) ?: false
                            if (isAccepted) {
                                triggeredThreats = triggeredThreats + targetClass
                            }
                        }
                    }
                } else {
                    // 감지된 위협이 화면에서 모두 사라지면 타이머 리셋 및 트리거 내역 영구 삭제
                    threatStartTime = null
                    isThreatActive = false
                    triggeredThreats = emptySet()
                }
            }
    val gazeDetector = remember {
        GazeDetector(context).apply {
            onGazeDetected = { direction ->
                currentGaze = direction
            }
        }
    }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }

    DisposableEffect(Unit) {
        onDispose {
            objectDetector.close() // 화면이 완전히 꺼질 때 딱 한 번만 메모리 해제
            gazeDetector.close()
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
                            
                            objectDetector.detect(bitmap, rotationDegrees)
                            gazeDetector.detect(bitmap, timestamp)
                            
                            imageProxy.close()
                        }
                    }

                // 사용자가 선택한 카메라(전면 또는 후면)를 설정
                val cameraSelector = CameraSelector.Builder().requireLensFacing(lensFacing).build()

                cameraProvider.unbindAll()
                try {
                    cameraProvider.bindToLifecycle(
                        lifecycleOwner,
                        cameraSelector,
                        preview,
                        imageAnalysis
                    )
                    Log.d(TAG, "카메라 바인딩 성공! 방향: $lensFacing")
                } catch(e: Exception) {
                    Log.e(TAG, "선택한 카메라를 열 수 없습니다.", e)
                }
            } catch (e: Exception) {
                Log.e(TAG, "카메라 바인딩 실패", e)
            }
        }, ContextCompat.getMainExecutor(context))

        onDispose {
            try {
                val cameraProvider = ProcessCameraProvider.getInstance(context).get()
                cameraProvider.unbindAll()
                // objectDetector 해제는 여기서 분리됨 (카메라 전환 시 해제되면 AI가 죽기 때문)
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

            // 감시 중임을 나타내는 화면 외곽선 테두리 렌더링
            drawRect(
                color = Color.Red,
                style = Stroke(
                    width = 15f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(40f, 20f), 0f)
                )
            )

            drawIntoCanvas { canvas ->
                // 우측 상단 시스템 동작 상태(Status) 인디케이터 렌더링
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

                // 초록색 원
                canvas.nativeCanvas.drawCircle(
                    w - paddingRt - textWidth - circleRadius * 2 - 20f,
                    paddingTop - 20f,
                    circleRadius,
                    android.graphics.Paint().apply { color = android.graphics.Color.GREEN }
                )
                // 텍스트
                canvas.nativeCanvas.drawText(
                    indicatorText,
                    w - paddingRt - textWidth,
                    paddingTop,
                    indicatorPaint
                )

                // AI가 탐지한 객체들의 바운딩 박스와 Confidence 텍스트 레이블 오버레이
                detections.forEach { d ->
                    val top = d.ymin * h
                    val left = d.xmin * w
                    val bottom = d.ymax * h
                    val right = d.xmax * w

                    val boxColor = Color(0xFFFF1493) // 핑크색 (DeepPink)

                    drawRect(
                        color = boxColor,
                        topLeft = Offset(left, top),
                        size = Size(right - left, bottom - top),
                        style = Stroke(width = 10f)
                    )

                    // 텍스트와 배경 사각형 렌더링
                    val textStr = "${d.className.replaceFirstChar { it.uppercase() }} ${(d.score * 100).toInt()} %"
                    
                    val textPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.BLACK
                        textSize = 60f
                        isAntiAlias = true
                        typeface = android.graphics.Typeface.DEFAULT_BOLD
                    }
                    val bgPaint = android.graphics.Paint().apply {
                        color = android.graphics.Color.parseColor("#FF1493") // 핑크 바탕
                    }

                    val boxTextWidth = textPaint.measureText(textStr)
                    val textHeight = textPaint.descent() - textPaint.ascent()
                    
                    val textY = if (top - textHeight - 20f < 0f) top + textHeight + 20f else top - 10f
                    val textX = left
                    
                    // 핑크 배경 칠하기
                    canvas.nativeCanvas.drawRect(
                        textX, 
                        textY + textPaint.ascent() - 15f, 
                        textX + boxTextWidth + 30f, 
                        textY + textPaint.descent() + 15f, 
                        bgPaint
                    )

                    // 검은 텍스트 쓰기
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

        // 경고 배너 UI (적발 상태일 때만 렌더링)
        if (isThreatActive) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xCCFF0000)) // 반투명 붉은색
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

        // 시선 정보 실시간 인디케이터 (좌측 상단)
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
