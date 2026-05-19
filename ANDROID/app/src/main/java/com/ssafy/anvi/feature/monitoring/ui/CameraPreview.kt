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
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntSize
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

// examinee count 기반 synthetic 트리거 클래스명 — AnviQueryGenerator 의 분기 키와 일치.
private const val EVENT_EXAMINEE_ABSENT = "examinee_absent"
private const val EVENT_EXTRA_PERSON = "extra_person"
private val EXAMINEE_EVENTS = setOf(EVENT_EXAMINEE_ABSENT, EVENT_EXTRA_PERSON)
private const val EXAMINEE_CLASS_NAME = "examinee"

@Composable
fun CameraPreview(
    modifier: Modifier = Modifier,
    onCheatingDetected: ((Bitmap, DetectionResult) -> Boolean)? = null,
    // 시험 진행 화면 등 운영 컨텍스트에서는 응시자가 카메라를 임의로 바꿀 수 없어야 함.
    // 디버그/모니터링 테스트 화면에서만 true.
    showCameraSwitch: Boolean = true,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var detections by remember { mutableStateOf(emptyList<DetectionResult>()) }
    var triggeredThreats by remember { mutableStateOf(setOf<String>()) }

    // 분석기 스레드에서 가장 최근 frame 을 onDetections 콜백이 읽을 수 있도록 보관
    val latestFrameHolder = remember { arrayOfNulls<Bitmap>(1) }

    // YOLO 결과 좌표는 회전 후 frame (가로 세로 보정 완료) 기준 정규화 [0~1].
    // PreviewView 가 FILL_CENTER 로 frame 을 crop 해 표시하므로,
    // Canvas 에서 박스를 그릴 때 visible 영역 매핑을 위해 frame 의 실제 가로/세로가 필요.
    var frameSize by remember { mutableStateOf<IntSize?>(null) }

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
                val now = System.currentTimeMillis()

                // 공통 디바운스 + 트리거 시도 — 같은 클래스가 윈도우 내 임계 회수만큼 잡혀야 콜백 발화.
                // 이미 triggered 인 클래스는 reset 될 때까지 재발화 X.
                fun tryTrigger(cls: String, makeDetection: () -> DetectionResult): Boolean {
                    if (cls in triggeredThreats) return false

                    val windowStart = threatWindowStarts[cls]
                    if (windowStart == null || now - windowStart > THREAT_WINDOW_MS) {
                        threatWindowStarts[cls] = now
                        threatCounts[cls] = 1
                    } else {
                        threatCounts[cls] = (threatCounts[cls] ?: 0) + 1
                    }

                    if ((threatCounts[cls] ?: 0) < THREAT_COUNT_THRESHOLD) return false

                    val frame = latestFrameHolder[0] ?: return false
                    val accepted = onCheatingDetected?.invoke(frame, makeDetection()) ?: false
                    if (accepted) {
                        triggeredThreats = triggeredThreats + cls
                        threatCounts.remove(cls)
                        threatWindowStarts.remove(cls)
                    }
                    return accepted
                }

                // (1) 객체 부정 클래스 (book, cell_phone, earphone, mask, smartwatch).
                //     examinee/laptop 은 ANVI_CHEATING_CLASS_IDS 에서 제외됨.
                val currentThreats = results.filter { it.classId in ObjectDetector.ANVI_CHEATING_CLASS_IDS }
                if (currentThreats.isEmpty()) {
                    // 객체 전체 소실 — 객체 트리거 이력만 리셋 (examinee 이벤트는 별도 관리).
                    triggeredThreats = triggeredThreats.intersect(EXAMINEE_EVENTS)
                } else {
                    for (threat in currentThreats) {
                        tryTrigger(threat.className) { threat }
                    }
                }

                // (2) examinee count 기반 synthetic 트리거.
                //     모델은 사람을 모두 examinee 로 분류 — 0개=이탈, 1개=정상, ≥2개=다른 사람.
                val examinees = results.filter { it.className == EXAMINEE_CLASS_NAME }
                when {
                    examinees.size == 1 -> {
                        // 정상 — examinee 이벤트 트리거·카운트 모두 리셋
                        triggeredThreats = triggeredThreats - EXAMINEE_EVENTS
                        EXAMINEE_EVENTS.forEach {
                            threatCounts.remove(it)
                            threatWindowStarts.remove(it)
                        }
                    }
                    examinees.isEmpty() -> {
                        // 응시자 이탈 — 전체 프레임을 VLM 에 전달
                        tryTrigger(EVENT_EXAMINEE_ABSENT) {
                            DetectionResult(
                                xmin = 0f, ymin = 0f, xmax = 1f, ymax = 1f,
                                score = 1f, classId = -1, className = EVENT_EXAMINEE_ABSENT,
                            )
                        }
                    }
                    else -> {
                        // examinees.size >= 2 — 모든 examinee bbox 의 union 영역
                        tryTrigger(EVENT_EXTRA_PERSON) {
                            DetectionResult(
                                xmin = examinees.minOf { it.xmin },
                                ymin = examinees.minOf { it.ymin },
                                xmax = examinees.maxOf { it.xmax },
                                ymax = examinees.maxOf { it.ymax },
                                score = 1f, classId = -1, className = EVENT_EXTRA_PERSON,
                            )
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

                            // YOLO 결과 좌표는 회전 후 frame 기준 — 90/270° 회전이면 가로·세로가 바뀜.
                            val rotatedW = if (rotationDegrees == 90 || rotationDegrees == 270) bitmap.height else bitmap.width
                            val rotatedH = if (rotationDegrees == 90 || rotationDegrees == 270) bitmap.width else bitmap.height
                            // ObjectDetector 가 모델 입력을 항상 landscape (w >= h) 로 강제하므로
                            // frameSize 도 같은 기준으로 정규화 — bbox 좌표 매핑이 어긋나지 않게.
                            val landscape = if (rotatedW >= rotatedH) {
                                IntSize(rotatedW, rotatedH)
                            } else {
                                IntSize(rotatedH, rotatedW)
                            }
                            if (frameSize != landscape) frameSize = landscape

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

            // PreviewView 기본 scaleType = FILL_CENTER → 영상은 비율 유지하며 view 를 꽉 채우고 넘치는 부분은 crop.
            // YOLO 좌표가 frame 전체 기준이므로 Canvas 전체에 그대로 매핑하면 crop 만큼 박스가 어긋남.
            // → frame 의 실제 표시 영역(viewport) 을 직접 계산해 그 안에서만 정규화 좌표를 매핑한다.
            // viewport 가 캔버스 밖으로 확장되는 부분은 자연 클립되어 화면에 보이지 않음 (정확).
            val viewport = frameSize?.let { fs ->
                val cw = size.width
                val ch = size.height
                val fw = fs.width.toFloat()
                val fh = fs.height.toFloat()
                if (fw <= 0f || fh <= 0f) null
                else {
                    val scale = maxOf(cw / fw, ch / fh) // FILL: 큰 쪽 기준
                    val dispW = fw * scale
                    val dispH = fh * scale
                    val ox = (cw - dispW) / 2f
                    val oy = (ch - dispH) / 2f
                    Rect(ox, oy, ox + dispW, oy + dispH)
                }
            }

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
                    viewport = viewport,
                )
            }
        }

        if (showCameraSwitch) {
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
}
