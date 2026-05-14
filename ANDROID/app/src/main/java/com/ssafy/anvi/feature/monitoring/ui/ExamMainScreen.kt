package com.ssafy.anvi.feature.monitoring.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.BuildConfig
import com.ssafy.anvi.core.ai.AnviQueryGenerator
import com.ssafy.anvi.core.ai.FaceBlurEngine
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppElevation
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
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
import com.ssafy.anvi.feature.monitoring.data.remote.DetectionLogApi
import com.ssafy.anvi.feature.monitoring.ui.component.ProctoringDebugOverlay
import com.ssafy.anvi.feature.monitoring.vlm_test.VlmViewModel
import kotlinx.coroutines.launch

/**
 * 시험 진행 메인 화면 — 응시자가 시험을 보는 동안 백그라운드에서 부정행위 감시 파이프라인이 돈다.
 *
 * **운영 모드** ([proctoringDebugMode] = false):
 * - 가로 화면 + 전면 카메라 프리뷰 + "AI 모니터링 중" 배지 + "시험 종료" 버튼만 노출.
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
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    DisposableEffect(activity) {
        val originalOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE

        onDispose {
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
    val sink = remember(session?.accessToken, session?.examineeId) {
        buildEvidenceSink(context, session)
    }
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
        // 진입 즉시 백그라운드에서 VLM (~2.5GB Gemma) GPU 로딩 시작
        vlmViewModel.initializeVlm()
    }

    DisposableEffect(blurEngine) {
        onDispose { blurEngine.close() }
    }

    // 컨테이너에 inset padding 을 걸지 않음 — 카메라 프리뷰가 status/nav bar 밑까지 깔리도록.
    // 가로 모드에서 nav bar 가 한쪽에 붙어 검정 띠가 생기던 문제 회피.
    // UI 오버레이(배지, 종료 버튼, 디버그 패널)는 각자 .systemBarsPadding() 으로 안전 영역 안에 배치.
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
    ) {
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

        Row(
            modifier = Modifier
                .align(Alignment.TopStart)
                .systemBarsPadding()
                .padding(AppSpacing.lg)
                .background(Color(0xCC111111), RoundedCornerShape(AppRadius.pill))
                .padding(horizontal = AppSpacing.md, vertical = AppSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)
        ) {
            Box(
                modifier = Modifier
                    .size(AppSize.statusDotSize)
                    .background(AppColors.controlSuccess, CircleShape)
            )
            Text(
                text = if (vlmViewModel.isInitializing) "AI 모델 로딩 중..." else "AI 모니터링 중",
                color = Color.White,
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        Button(
            onClick = onEndExamClick,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .systemBarsPadding()
                .padding(AppSpacing.lg),
            shape = RoundedCornerShape(AppRadius.pill),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = AppElevation.xl,
                pressedElevation = AppElevation.md
            ),
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.errorText,
                contentColor = AppColors.textInverse
            )
        ) {
            Text(
                text = "시험 종료",
                modifier = Modifier.padding(
                    horizontal = AppSpacing.md,
                    vertical = AppSpacing.xs
                ),
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        if (proctoringDebugMode) {
            ProctoringDebugOverlay(
                state = pipelineState,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .systemBarsPadding()
                    .padding(top = 56.dp, start = AppSpacing.lg, end = AppSpacing.lg),
            )

            pipelineState.lastEvidence?.let { ev ->
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .systemBarsPadding()
                        .padding(AppSpacing.lg)
                        .fillMaxWidth()
                        .background(Color(0xCC000000), RoundedCornerShape(AppRadius.mdLg))
                        .padding(AppSpacing.lg)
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
        }
    }
}

@Composable
private fun PermissionFallback(
    modifier: Modifier = Modifier,
    onRequestPermission: () -> Unit
) {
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
            colors = ButtonDefaults.buttonColors(
                containerColor = AppColors.primary,
                contentColor = AppColors.textInverse
            )
        ) {
            Text("권한 허용")
        }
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
 * | 세션      | DEBUG | sink                                           |
 * |-----------|-------|------------------------------------------------|
 * | 있음      | true  | Composite(LocalFile + Http) — 두 곳 동시 검증  |
 * | 있음      | false | Http 단독 — 운영 단말 누적 0                   |
 * | 없음/무효 | -     | LocalFile 단독 — Mock E2E 등 로그인 건너뛴 진입 |
 *
 * 세션은 PIN 로그인(`POST /api/v1/app/auth/{accessUrl}/login`) 성공 시
 * [ExamEntrySessionStore] 에 보관됨. ExamMain 진입 시점엔 정상 흐름이라면
 * 항상 채워져 있고, Mock E2E (LauncherScreen → ExamMain 직진) 시에만 null.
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

    val httpSink = HttpEvidenceSink(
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
