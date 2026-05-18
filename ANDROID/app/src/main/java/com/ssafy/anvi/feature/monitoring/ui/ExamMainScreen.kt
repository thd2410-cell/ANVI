package com.ssafy.anvi.feature.monitoring.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.BuildConfig
import com.ssafy.anvi.core.ai.AnviQueryGenerator
import com.ssafy.anvi.core.ai.FaceBlurEngine
import com.ssafy.anvi.core.ai.ModelPreloader
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.core.network.NetworkClient
import com.ssafy.anvi.feature.entry.data.session.ExamEntrySessionStore
import com.ssafy.anvi.feature.entry.model.ExamEntrySession
import com.ssafy.anvi.feature.monitoring.data.CompositeEvidenceSink
import com.ssafy.anvi.feature.monitoring.data.HttpEvidenceSink
import com.ssafy.anvi.feature.monitoring.data.LocalFileEvidenceSink
import com.ssafy.anvi.feature.monitoring.data.ProctoringEvidenceSink
import com.ssafy.anvi.feature.monitoring.data.ProctoringPipeline
import com.ssafy.anvi.feature.monitoring.data.Stage
import com.ssafy.anvi.feature.monitoring.data.StepStatus
import com.ssafy.anvi.feature.monitoring.data.remote.DetectionLogApi
import com.ssafy.anvi.feature.monitoring.ui.component.ProctoringDebugOverlay
import com.ssafy.anvi.feature.monitoring.vlm_test.VlmViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 시험 진행 메인 화면 — 응시자가 시험을 보는 동안 백그라운드에서 부정행위 감시 파이프라인이 돈다.
 *
 * **운영 모드** ([proctoringDebugMode] = false):
 * - 가로 화면 + 전면 카메라 프리뷰 + 우상단 작은 "종료" 버튼만 노출.
 * - YOLO/VLM/블러/sink 파이프라인은 백그라운드로 동작 (응시자에게 보이지 않음).
 *
 * **디버그 모드** ([proctoringDebugMode] = true):
 * - 운영 모드 위에 [ProctoringDebugOverlay] + 마지막 evidence 응답 텍스트 패널 + 카메라 전환 버튼 노출.
 * - LauncherScreen 의 "전체 시험 진행 (Mock E2E)" 버튼에서만 true 로 진입.
 */
@Composable
fun ExamMainScreen(
        modifier: Modifier = Modifier,
        onEndExamClick: () -> Unit,
        proctoringDebugMode: Boolean = false,
) {
    BackHandler(onBack = onEndExamClick)

    val context = LocalContext.current
    val activity = context.findActivity()

    var hasCameraPermission by remember {
        mutableStateOf(
                ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) ==
                        PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher =
            rememberLauncherForActivityResult(
                    contract = ActivityResultContracts.RequestPermission(),
                    onResult = { granted -> hasCameraPermission = granted }
            )

    // 단일 LANDSCAPE 로 잠금 — SENSOR_LANDSCAPE 는 두 가로 방향 사이를 회전해
    // 카메라 프레임/뷰 좌표계가 어긋나면서 bbox 가 잘못된 위치에 그려졌음.
    // 동시에 시스템 바를 모두 숨겨 풀스크린으로 통일 (응시자 시야 깨끗하게).
    // FLAG_KEEP_SCREEN_ON: 시험 진행 중 디스플레이 자동 절전 차단 — 카메라 감독이 끊기지 않도록.
    DisposableEffect(activity) {
        val originalOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE

        val window = activity?.window
        window?.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        controller?.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())

        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            window?.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
            if (activity != null && originalOrientation != null) {
                activity.requestedOrientation = originalOrientation
            }
        }
    }

    LaunchedEffect(hasCameraPermission) {
        if (!hasCameraPermission) {
            permissionLauncher.launch(Manifest.permission.CAMERA)
        }
    }

    // 프록터링 파이프라인 인스턴스 — VLM·블러·sink 가 한 번 만들어져 화면 떠날 때 정리됨.
    val vlmViewModel: VlmViewModel = viewModel()
    val queryGenerator = remember { AnviQueryGenerator() }
    val blurEngine = remember { FaceBlurEngine(context) }
    // Sink 구성 정책 (buildEvidenceSink 참고):
    //   세션 있음 (PIN 로그인 정상 진입) → debug=Composite(LocalFile+Http) / release=Http 단독
    //   세션 없음 (Mock E2E 직진 진입)   → LocalFile 단독 (네트워크 호출 X)
    val session by ExamEntrySessionStore.session.collectAsState()
    val sink =
            remember(session?.accessToken, session?.examineeId) {
                buildEvidenceSink(context, session)
            }
    val pipeline =
            remember(vlmViewModel) {
                ProctoringPipeline(
                        vlmEngine = vlmViewModel.vlmEngine,
                        queryGenerator = queryGenerator,
                        blurEngine = blurEngine,
                        sink = sink,
                )
            }
    val pipelineState by pipeline.state.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    var showDebugDialog by remember { mutableStateOf(false) }
    // 다이얼로그가 열릴 때마다 1회 IO 로 모델 파일 상태를 갱신.
    // 릴리즈 빌드는 run-as 가 막혀서 adb 로 파일 확인이 불가 — 화면에 직접 노출하기 위함.
    var modelFileInfo by remember { mutableStateOf<ModelFileInfo?>(null) }
    LaunchedEffect(showDebugDialog) {
        if (showDebugDialog) {
            modelFileInfo = withContext(Dispatchers.IO) {
                inspectModelFile(context)
            }
        }
    }

    // 모델 다운로드는 MainActivity.onCreate 의 ModelPreloader 가 책임진다.
    // 여기서는 READY 가 된 시점에만 VLM init 을 트리거 — 시험에 들어왔을 때
    // 다운로드가 아직 진행 중이면 완료될 때까지 대기, 즉시 사용 가능 상태가 되면 곧바로 init.
    val modelState by ModelPreloader.state.collectAsState()
    LaunchedEffect(modelState) {
        if (modelState == ModelPreloader.State.READY) {
            vlmViewModel.initializeVlm()
        }
    }

    DisposableEffect(blurEngine) { onDispose { blurEngine.close() } }

    // 컨테이너에 inset padding 을 걸지 않음 — 카메라 프리뷰가 status/nav bar 밑까지 깔리도록.
    // 가로 모드에서 nav bar 가 한쪽에 붙어 검정 띠가 생기던 문제 회피.
    // UI 오버레이(배지, 종료 버튼, 디버그 패널)는 각자 .systemBarsPadding() 으로 안전 영역 안에 배치.
    Box(modifier = modifier.fillMaxSize().background(Color.Black)) {
        if (hasCameraPermission) {
            CameraPreview(
                    modifier = Modifier.fillMaxSize(),
                    showCameraSwitch = proctoringDebugMode,
                    onCheatingDetected = { frame, detection ->
                        if (!vlmViewModel.vlmEngine.isReady) return@CameraPreview false
                        if (pipelineState.stage != Stage.IDLE) return@CameraPreview false

                        coroutineScope.launch {
                            pipeline.process(frame = frame, detection = detection)
                        }
                        true
                    }
            )
        } else {
            PermissionFallback(
                    modifier = Modifier.align(Alignment.Center),
                    onRequestPermission = { permissionLauncher.launch(Manifest.permission.CAMERA) }
            )
        }

        // VLM 추론 활동 인디케이터 — 추론 중이면 primary 색상으로 켜지고, 아니면 dim.
        // 운영자가 멀리서도 "지금 AI 가 판단 중" 임을 알 수 있는 작은 신호.
        val vlmActive = pipelineState.vlmStatus == StepStatus.RUNNING
        Box(
                modifier = Modifier
                        .align(Alignment.TopStart)
                        .systemBarsPadding()
                        .padding(AppSpacing.sm)
                        .size(10.dp)
                        .background(
                                // 연두 (LawnGreen) — 까만 카메라 위에서도 한눈에 띄도록.
                                color = if (vlmActive) Color(0xFF7CFC00) else Color(0x33FFFFFF),
                                shape = CircleShape,
                        ),
        )

        // 짧게 탭 → 시험 종료, 길게 누르기 → VLM/감독 진단 다이얼로그.
        // 응시자 입장에서는 평범한 종료 버튼으로 보이고, 운영자/개발자가 long-press 로 상태 확인.
        Surface(
                modifier = Modifier
                        .align(Alignment.TopEnd)
                        .systemBarsPadding()
                        .padding(AppSpacing.sm)
                        .pointerInput(Unit) {
                            detectTapGestures(
                                    onTap = { onEndExamClick() },
                                    onLongPress = { showDebugDialog = true },
                            )
                        },
                shape = RoundedCornerShape(AppRadius.pill),
                color = Color(0x99000000),
        ) {
            Text(
                    text = "시험 종료",
                    modifier = Modifier.padding(
                            horizontal = AppSpacing.sm,
                            vertical = AppSpacing.xs,
                    ),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
            )
        }

        if (showDebugDialog) {
            ProctoringDiagnosticDialog(
                    state = pipelineState,
                    vlmReady = vlmViewModel.vlmEngine.isReady,
                    vlmInitializing = vlmViewModel.isInitializing,
                    modelStateLabel = modelState.name,
                    modelFileInfo = modelFileInfo,
                    onDismiss = { showDebugDialog = false },
            )
        }

        if (proctoringDebugMode) {
            ProctoringDebugOverlay(
                    state = pipelineState,
                    modifier =
                            Modifier.align(Alignment.TopStart)
                                    .systemBarsPadding()
                                    .padding(
                                            top = 56.dp,
                                            start = AppSpacing.lg,
                                            end = AppSpacing.lg
                                    ),
            )

            pipelineState.lastEvidence?.let { ev ->
                Box(
                        modifier =
                                Modifier.align(Alignment.BottomCenter)
                                        .systemBarsPadding()
                                        .padding(AppSpacing.lg)
                                        .fillMaxWidth()
                                        .background(
                                                Color(0xCC000000),
                                                RoundedCornerShape(AppRadius.mdLg)
                                        )
                                        .padding(AppSpacing.lg)
                ) {
                    val j = ev.judgement
                    val header =
                            if (j != null) {
                                "📝 ${j.category} · ${j.title} (${j.confidence}% ${j.confidenceLabel})\n${j.description}"
                            } else {
                                "⚠️ JSON 파싱 실패 — 원문:\n${ev.vlmRawResponse}"
                            }
                    Text(text = header, color = Color.White, fontSize = 14.sp)
                }
            }
        }
    }
}

/**
 * 시험 종료 버튼 long-press 시 노출되는 진단 다이얼로그.
 * 응시자에게는 보이지 않으며, 운영자/개발자가 현재 VLM·감독 파이프라인 상태를 즉석 확인하기 위함.
 */
@Composable
private fun ProctoringDiagnosticDialog(
        state: com.ssafy.anvi.feature.monitoring.data.ProctoringPipelineState,
        vlmReady: Boolean,
        vlmInitializing: Boolean,
        modelStateLabel: String,
        modelFileInfo: ModelFileInfo?,
        onDismiss: () -> Unit,
) {
    AlertDialog(
            onDismissRequest = onDismiss,
            title = { Text("VLM / 감독 진단") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(AppSpacing.xs)) {
                    Text("VLM Ready: $vlmReady")
                    Text(
                            text = "초기화 진행 중: $vlmInitializing",
                            color = if (vlmInitializing) AppColors.primary else AppColors.textPrimary,
                    )
                    Text("모델 상태: $modelStateLabel")
                    if (modelFileInfo == null) {
                        Text("모델 파일: 확인 중...", fontSize = 12.sp)
                    } else if (!modelFileInfo.exists) {
                        Text(
                                text = "모델 파일: 존재하지 않음",
                                color = AppColors.errorText,
                                fontSize = 12.sp,
                        )
                    } else {
                        // 정상 모델은 ~2.5GB. 그보다 훨씬 작으면 HTML 에러 페이지일 가능성 높음.
                        val suspicious = modelFileInfo.sizeBytes < 2_000_000_000L
                        Text(
                                text = "모델 파일 크기: ${modelFileInfo.sizeBytes} bytes" +
                                        if (suspicious) " (비정상)" else "",
                                color = if (suspicious) AppColors.errorText else AppColors.textPrimary,
                                fontSize = 12.sp,
                        )
                        modelFileInfo.preview?.let {
                            Text(
                                    text = "내용 미리보기: $it",
                                    color = AppColors.errorText,
                                    fontSize = 12.sp,
                            )
                        }
                    }
                    HorizontalDivider()
                    Text("현재 단계: ${state.stage}")
                    Text("전송 성공: ${state.sentCount}건")
                    Text(
                            text = "전송 실패: ${state.failCount}건",
                            color = if (state.failCount > 0) AppColors.errorText else AppColors.textPrimary,
                    )
                    Text("스킵(부정아님): ${state.skippedNotCheating}건")
                    Text("스킵(이미 보고됨): ${state.skippedAlreadyReported}회")
                    Text("스킵(busy): ${state.skippedDueToBusy}회")
                    state.lastSinkError?.let {
                        Text("최근 실패: $it", color = AppColors.errorText, fontSize = 12.sp)
                    }
                    val ev = state.lastEvidence
                    if (ev != null) {
                        HorizontalDivider()
                        Text("마지막 evidence", fontWeight = FontWeight.Bold)
                        Text("- 클래스: ${ev.detection.className}")
                        Text(
                                "- 판정: ${ev.judgement?.category ?: "(파싱 실패)"} " +
                                        "(${ev.judgement?.confidence ?: "-"}%)"
                        )
                        Text("- VLM ${ev.vlmLatencyMs}ms / Blur ${ev.blurLatencyMs}ms")
                        Text(
                                "- 응답: ${ev.vlmRawResponse.take(160)}",
                                fontSize = 12.sp,
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = onDismiss) { Text("닫기") }
            },
    )
}

/**
 * 진단 다이얼로그가 1회 IO 로 모델 파일 상태를 가져올 때 쓰는 스냅샷.
 * release 빌드는 `adb run-as` 가 막혀 있어 잘못 다운로드된 파일 내용을 화면에 직접 보여주기 위함.
 */
private data class ModelFileInfo(
        val exists: Boolean,
        val sizeBytes: Long,
        /** HTML 에러 페이지처럼 작은 파일(< 10KB) 인 경우에만 채워짐. 정상 모델은 너무 커서 미리보기 의미 없음. */
        val preview: String?,
)

private const val MODEL_FILE_NAME = "gemma-4-E2B-it.litertlm"
private const val MODEL_PREVIEW_THRESHOLD_BYTES = 10_000L

private fun inspectModelFile(context: Context): ModelFileInfo {
    val file = File(context.filesDir, MODEL_FILE_NAME)
    if (!file.exists()) return ModelFileInfo(exists = false, sizeBytes = 0L, preview = null)
    val size = file.length()
    val preview = if (size in 1..MODEL_PREVIEW_THRESHOLD_BYTES) {
        runCatching { file.readText().take(300) }.getOrNull()
    } else {
        null
    }
    return ModelFileInfo(exists = true, sizeBytes = size, preview = preview)
}

@Composable
private fun PermissionFallback(modifier: Modifier = Modifier, onRequestPermission: () -> Unit) {
    Column(
            modifier = modifier,
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(AppSpacing.md)
    ) {
        Text(
                text = "카메라 권한이 필요합니다",
                color = Color.White,
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
        )
        Button(
                onClick = onRequestPermission,
                shape = RoundedCornerShape(AppRadius.mdLg),
                colors =
                        ButtonDefaults.buttonColors(
                                containerColor = AppColors.primary,
                                contentColor = AppColors.textInverse
                        )
        ) { Text("권한 허용") }
    }
}

private tailrec fun Context.findActivity(): Activity? {
    return when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }
}

/**
 * Sink 구성 정책 (세션 유무 × BuildConfig.DEBUG):
 *
 * | 세션 | DEBUG | sink | |-----------|-------|------------------------------------------------| | 있음
 * | true | Composite(LocalFile + Http) — 두 곳 동시 검증 | | 있음 | false | Http 단독 — 운영 단말 누적 0 | | 없음/무효
 * | - | LocalFile 단독 — Mock E2E 등 로그인 건너뛴 진입 |
 *
 * 세션은 PIN 로그인(`POST /api/v1/app/auth/{accessUrl}/login`) 성공 시 [ExamEntrySessionStore] 에 보관됨.
 * ExamMain 진입 시점엔 정상 흐름이라면 항상 채워져 있고, Mock E2E (LauncherScreen → ExamMain 직진) 시에만 null.
 */
private fun buildEvidenceSink(
        context: Context,
        session: ExamEntrySession?,
): ProctoringEvidenceSink {
    val token = session?.accessToken.orEmpty()
    val examineeId = session?.examineeId ?: -1
    val hasAuth = token.isNotBlank() && examineeId > 0

    val localSink = LocalFileEvidenceSink(context)
    if (!hasAuth) return localSink

    val httpSink =
            HttpEvidenceSink(
                    api = NetworkClient.retrofit.create(DetectionLogApi::class.java),
                    accessToken = token,
                    examineeId = examineeId,
            )
    return if (BuildConfig.DEBUG) {
        CompositeEvidenceSink(localSink, httpSink)
    } else {
        httpSink
    }
}
