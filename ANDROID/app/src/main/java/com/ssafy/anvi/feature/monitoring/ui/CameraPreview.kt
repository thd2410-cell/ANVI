package com.ssafy.anvi.feature.monitoring.ui

import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import android.graphics.Bitmap
import com.ssafy.anvi.feature.monitoring.data.DetectionPalette
import com.ssafy.anvi.feature.monitoring.data.DetectionResult
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector
import com.ssafy.anvi.feature.monitoring.ui.component.DetectionBoxStyle
import com.ssafy.anvi.feature.monitoring.ui.component.drawDetectionBox
import java.util.concurrent.Executors

private const val TAG = "CameraPreview"

// VLM 호출 debouncing 파라미터.
// YOLO 프레임 주기(약 0.5초) 기준으로 3초 윈도우 = 최대 6 frame, 임계 5회.
// → 윈도우 내 5 frame 이상 같은 클래스 부정 객체가 잡혀야 VLM 발화 (mis-detect 1~2 frame 흡수).
private const val THREAT_WINDOW_MS = 3000L
private const val THREAT_COUNT_THRESHOLD = 5

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onCheatingDetected: ((Bitmap, DetectionResult) -> Boolean)? = null
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var detections by remember { mutableStateOf(emptyList<DetectionResult>()) }
    var triggeredThreats by remember { mutableStateOf(setOf<String>()) }

    // 분석기 스레드에서 가장 최근 frame 을 onDetections 콜백이 읽을 수 있도록 보관
    val latestFrameHolder = remember { arrayOfNulls<Bitmap>(1) }

    // 클래스별 debouncing 상태:
    // - threatCounts[cls] = 현재 윈도우 내 누적 감지 횟수
    // - threatWindowStarts[cls] = 윈도우 시작 시각 (ms). now-start > THREAT_WINDOW_MS 면 윈도우 만료 → 카운트 리셋
    // VLM 발화 조건: 윈도우 내 카운트 >= THREAT_COUNT_THRESHOLD 이고 아직 triggeredThreats 에 없을 때
    val threatCounts = remember { mutableMapOf<String, Int>() }
    val threatWindowStarts = remember { mutableMapOf<String, Long>() }

    var lensFacing by remember { mutableIntStateOf(CameraSelector.LENS_FACING_FRONT) }

    val objectDetector = remember {
        ObjectDetector(context).apply {
            onDetections = { results ->
                detections = results

                // ObjectDetector 가 정의한 부정 클래스 ID 셋 (book, cell_phone, earphone,
                // extra_person, mask, smartwatch). examinee/laptop 은 정상.
                val currentThreats = results.filter { it.classId in ObjectDetector.ANVI_CHEATING_CLASS_IDS }

                if (currentThreats.isEmpty()) {
                    // 객체 전체 소실 — 트리거 이력 리셋. 카운트는 자연 만료로 정리됨.
                    triggeredThreats = emptySet()
                } else {
                    val now = System.currentTimeMillis()

                    for (threat in currentThreats) {
                        val cls = threat.className
                        if (cls in triggeredThreats) continue // 이미 발화된 클래스 — 재발화 X

                        val windowStart = threatWindowStarts[cls]
                        if (windowStart == null || now - windowStart > THREAT_WINDOW_MS) {
                            // 윈도우 새로 시작 (첫 감지 또는 만료 후 재감지)
                            threatWindowStarts[cls] = now
                            threatCounts[cls] = 1
                        } else {
                            threatCounts[cls] = (threatCounts[cls] ?: 0) + 1
                        }

                        val count = threatCounts[cls] ?: 0
                        if (count < THREAT_COUNT_THRESHOLD) continue

                        // 임계 도달 — VLM 호출 시도. pipeline 이 수락하면 triggered 등록 + 카운트 클리어.
                        val frame = latestFrameHolder[0]
                        val isAccepted = if (frame != null && onCheatingDetected != null) {
                            onCheatingDetected.invoke(frame, threat)
                        } else false
                        if (isAccepted) {
                            triggeredThreats = triggeredThreats + cls
                            threatCounts.remove(cls)
                            threatWindowStarts.remove(cls)
                        }
                    }
                }
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            objectDetector.close()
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

                            // onDetections 가 직후 동기 발화하므로 그 시점에 사용할 frame 보관
                            latestFrameHolder[0] = bitmap
                            objectDetector.detect(bitmap, rotationDegrees)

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

        // 전면 카메라는 PreviewView 가 자동으로 mirror 표시하지만 ImageAnalysis 의 raw frame 은 sensor 좌표계 그대로다.
        // 그래서 모델 좌표를 그대로 그리면 박스가 좌우 반전되어 보임 — 전면 카메라일 때만 x 축 mirror 보정.
        val mirrorX = lensFacing == CameraSelector.LENS_FACING_FRONT

        Canvas(modifier = Modifier.matchParentSize()) {
            val strokePx = DetectionBoxStyle.STROKE_DP.dp.toPx()
            val labelPx = DetectionBoxStyle.LABEL_TEXT_SP.sp.toPx()
            val labelPadPx = DetectionBoxStyle.LABEL_PADDING_DP.dp.toPx()
            val labelCornerPx = DetectionBoxStyle.LABEL_CORNER_DP.dp.toPx()

            detections.forEach { d ->
                val score = (d.score * 100).toInt()
                val label = "${DetectionPalette.koreanLabel(d.className)} ${score}%"
                drawDetectionBox(
                    xmin = d.xmin, ymin = d.ymin, xmax = d.xmax, ymax = d.ymax,
                    color = DetectionPalette.colorFor(d.className),
                    label = label,
                    strokeWidthPx = strokePx,
                    labelTextSizePx = labelPx,
                    labelPaddingPx = labelPadPx,
                    labelCornerPx = labelCornerPx,
                    mirrorX = mirrorX,
                )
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
    }
}
