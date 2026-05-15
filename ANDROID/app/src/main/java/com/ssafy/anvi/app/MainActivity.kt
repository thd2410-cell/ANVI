package com.ssafy.anvi.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.core.ai.ModelDownloader
import com.ssafy.anvi.core.ai.ModelPreloader
import com.ssafy.anvi.core.ai.face.FaceReferenceStore
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.camerasetting.ui.CameraSettingRoute
import com.ssafy.anvi.feature.camerasetting.viewmodel.CameraPrecheckViewModel
import com.ssafy.anvi.feature.surroundings.ui.EnvironmentCaptureRoute
import com.ssafy.anvi.feature.surroundings.viewmodel.EnvironmentPrecheckViewModel
import com.ssafy.anvi.feature.devicecheck.ui.DeviceCheckScreen
import com.ssafy.anvi.feature.devicecheck.viewmodel.DeviceCheckApiViewModel
import com.ssafy.anvi.feature.home.ui.HomeScreen
import com.ssafy.anvi.feature.identity.ui.face.FaceVerificationRoute
import com.ssafy.anvi.feature.identity.ui.face.FaceVerificationSuccessScreen
import com.ssafy.anvi.feature.identity.ui.ocr.OcrResultRoute
import com.ssafy.anvi.feature.identity.ui.IdentityVerificationRoute
import com.ssafy.anvi.feature.identity.viewmodel.IdentityPrecheckViewModel
import com.ssafy.anvi.feature.identity.viewmodel.IdentityVerificationViewModel
import com.ssafy.anvi.feature.monitoring.data.remote.ExamSseManager
import com.ssafy.anvi.feature.monitoring.model.ExamSseConnectionState
import com.ssafy.anvi.feature.monitoring.model.ExamSseEvent
import com.ssafy.anvi.feature.monitoring.ui.ExamEndScreen
import com.ssafy.anvi.feature.monitoring.ui.ExamMainScreen
import com.ssafy.anvi.feature.monitoring.ui.ExamWaitingScreen
import com.ssafy.anvi.feature.monitoring.ui.MonitoringScreen
import com.ssafy.anvi.feature.monitoring.viewmodel.HeartbeatViewModel
import com.ssafy.anvi.feature.entry.ui.AnviPinInputScreen
import com.ssafy.anvi.feature.entry.ui.QrRegistrationScreen
import com.ssafy.anvi.feature.entry.util.AccessUrlParser
import com.ssafy.anvi.feature.monitoring.ui.ObjectDetectionTestScreen
import com.ssafy.anvi.feature.entry.data.session.ExamEntrySessionStore
import com.ssafy.anvi.feature.entry.model.ExamEntrySession
import com.ssafy.anvi.feature.entry.viewmodel.AiDelegateViewModel
import com.ssafy.anvi.feature.entry.viewmodel.ExamEntryLoginViewModel
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector
import com.ssafy.anvi.feature.entry.viewmodel.DeviceStatusViewModel
import com.ssafy.anvi.feature.entry.viewmodel.PrecheckResumeViewModel
import com.ssafy.anvi.feature.monitoring.ui.ProctoringPipelineTestScreen
import com.ssafy.anvi.feature.monitoring.vlm_test.VlmTestScreen
import com.ssafy.anvi.feature.privacy.ui.FaceBlurTestScreen
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId

private const val EXAM_FLOW_TAG = "MainActivityExamFlow"

class MainActivity : ComponentActivity() {
    private var deepLinkUrl by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // VLM 紐⑤뜽(??2.5GB)???⑤쭚???놁쑝硫?諛깃렇?쇱슫?쒖뿉???ㅼ슫濡쒕뱶 ?쒖옉.
        // ?대? ?뺤긽 ?ш린濡?議댁옱?섎㈃ 利됱떆 READY 濡??꾩씠 (no-op).
        ModelPreloader.ensureDownloadStarted(this)
        deepLinkUrl = intent?.dataString
        enableEdgeToEdge()
        setContent {
            ANVITheme {
                MainEntryPoint(deepLinkUrl = deepLinkUrl)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkUrl = intent.dataString
    }
}

private enum class TestDestination {
    Launcher,
    Home,
    ExamQr,
    ExamPinInput,
    MonitoringGate,
    DeviceCheck,
    ExamMain,
    ExamEnd,
    IdentityCapture,
    OcrResult,
    FaceVerification,
    FaceVerificationSuccess,
    EnvironmentCapture,
    CameraSetting,
    ExamWaiting,
    Monitoring,
    VlmTest,
    FaceBlurTest,
    ProctoringPipelineTest,
    ObjectDetectionTest,
}

// ?쒗뿕 ?낆옣 怨??⑤룆 ?먭????뚮줈??援щ퀎???꾪빐 蹂꾨룄 ???
// ExamEntry ???쒗뿕 ?낆옣/ Standalone ???⑤룆 ?먭?,
private enum class PrecheckFlowMode {
    ExamEntry,
    Standalone,
}

private enum class ExamEndReason {
    Completed,
    AppExited,
}

@Composable
private fun MainEntryPoint(deepLinkUrl: String?) {
    // VLM 紐⑤뜽??以鍮꾨맆 ?뚭퉴吏 ?쒕뵫 ?붾㈃?쇰줈 ?ㅻⅨ 紐⑤뱺 ?붾㈃??寃뚯씠?낇븳??
    // 紐⑤컮??寃뚯엫??珥덇린 ?ㅼ슫濡쒕뱶 ?⑦꽩 ??READY 媛 ?섏뼱??蹂몃Ц(Scaffold + ?붾㈃ ?꾪솚)??而댄룷利덈맂??
    val modelDownloadState by ModelPreloader.state.collectAsState()
    val modelDownloadProgress by ModelPreloader.progress.collectAsState()
    // 다운로드 실패/지연 시 운영자/테스트가 강제 진입할 수 있는 우회 스위치.
    // 스킵 시 VLM 미초기화 상태로 시험 화면 진입 — YOLO 탐지/UI 는 동작하지만
    // VLM 기반 부정행위 판단은 발화하지 않음 (CameraPreview 의 isReady 체크가 차단).
    var modelDownloadSkipped by rememberSaveable { mutableStateOf(false) }
    if (modelDownloadState != ModelPreloader.State.READY && !modelDownloadSkipped) {
        LandingScreen(
            state = modelDownloadState,
            progress = modelDownloadProgress,
            onSkip = { modelDownloadSkipped = true },
            modifier = Modifier.fillMaxSize(),
        )
        return
    }

    val context = LocalContext.current
    val isDebugBuild = remember(context) {
        (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }
    val examEntryLoginViewModel: ExamEntryLoginViewModel = viewModel()
    val examEntryLoginUiState by examEntryLoginViewModel.uiState.collectAsState()
    val examEntrySession by ExamEntrySessionStore.session.collectAsState()
    val deviceCheckApiViewModel: DeviceCheckApiViewModel = viewModel()
    val deviceCheckApiUiState by deviceCheckApiViewModel.uiState.collectAsState()
    val aiDelegateViewModel: AiDelegateViewModel = viewModel()
    // release 鍮뚮뱶??LauncherScreen(?뚯뒪??吏꾩엯濡? ?먯껜瑜??몄텧?섏? ?딄퀬 HomeScreen ?쇰줈 吏곹뻾.
    // debug 留?LauncherScreen ?쇰줈 ?쒖옉 ???댄썑 BackHandler ??root 湲곗??쇰줈 遺꾧린.
    val rootDestination = remember(isDebugBuild) {
        if (isDebugBuild) TestDestination.Launcher else TestDestination.Home
    }
    var destination by rememberSaveable { mutableStateOf(rootDestination) }
    // Launcher ??"?꾩껜 ?쒗뿕 吏꾪뻾 (Mock E2E)" ?⑥텞 吏꾩엯 ?뚮옒洹?
    // true ????ExamMain ? ?붾쾭洹??ㅻ쾭?덉씠 + 移대찓???꾪솚 踰꾪듉 ?몄텧, ExamEnd 醫낅즺??Launcher 濡?蹂듦?.
    var isMockFullFlow by rememberSaveable { mutableStateOf(false) }
    val environmentPrecheckViewModel: EnvironmentPrecheckViewModel = viewModel()
    val environmentPrecheckUiState by environmentPrecheckViewModel.uiState.collectAsState()
    val cameraPrecheckViewModel: CameraPrecheckViewModel = viewModel()
    val cameraPrecheckUiState by cameraPrecheckViewModel.uiState.collectAsState()
    val precheckResumeViewModel: PrecheckResumeViewModel = viewModel()
    val precheckResumeUiState by precheckResumeViewModel.uiState.collectAsState()
    val deviceStatusViewModel: DeviceStatusViewModel = viewModel()
    val deviceStatusUiState by deviceStatusViewModel.uiState.collectAsState()
    val heartbeatViewModel: HeartbeatViewModel = viewModel()
    val examSseManager = remember { ExamSseManager() }
    // ?ъ슜?먭? ?쒗뿕 ?낆옣?몄? ?⑤룆 ?먭????ㅽ뻾?섎뒗吏 ???
    var precheckFlowMode by rememberSaveable { mutableStateOf(PrecheckFlowMode.Standalone) }
    var enteredAccessUrl by rememberSaveable { mutableStateOf("") }
    var enteredPinCode by rememberSaveable { mutableStateOf("") }
    var deviceCheckPassed by rememberSaveable { mutableStateOf(false) }
    var identityPassed by rememberSaveable { mutableStateOf(false) }
    var isMockExamEntry by rememberSaveable { mutableStateOf(false) }
    var scheduledStartMillis by rememberSaveable { mutableStateOf(0L) }
    var identityResetSignal by rememberSaveable { mutableStateOf(0) }
    var verifiedName by rememberSaveable { mutableStateOf("Hong Gil Dong") }
    var verifiedBirthDate by rememberSaveable { mutableStateOf("990101") }
    var verifiedFaceMatched by rememberSaveable { mutableStateOf(false) }
    var examEndReason by rememberSaveable { mutableStateOf(ExamEndReason.Completed.name) }
    var hasRequestedStartupCameraPermission by rememberSaveable { mutableStateOf(false) }
    var hasSentDevPau by rememberSaveable { mutableStateOf(false) }
    var hasSentDevCon by rememberSaveable { mutableStateOf(false) }
    var hasSentDevCmp by rememberSaveable { mutableStateOf(false) }
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { hasRequestedStartupCameraPermission = true }
    )

    LaunchedEffect(Unit) {
        val hasCameraPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (!hasCameraPermission && !hasRequestedStartupCameraPermission) {
            cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
        } else {
            hasRequestedStartupCameraPermission = true
        }
    }

    fun resetIdentityFlow() {
        identityResetSignal += 1
        verifiedName = "Hong Gil Dong"
        verifiedBirthDate = "990101"
        verifiedFaceMatched = false
        FaceReferenceStore.clear()
    }

    fun resetExamEntryFlow() {
        enteredAccessUrl = ""
        enteredPinCode = ""
        deviceCheckPassed = false
        identityPassed = false
        isMockExamEntry = false
        scheduledStartMillis = 0L
        examEndReason = ExamEndReason.Completed.name
        hasSentDevPau = false
        hasSentDevCon = false
        hasSentDevCmp = false
        examEntryLoginViewModel.clearSession()
        deviceCheckApiViewModel.clearError()
        deviceStatusViewModel.clearError()
        heartbeatViewModel.stopHeartbeat()
        heartbeatViewModel.clearError()
    }

    // ExamWaiting?먯꽌 ?댄깉?섎㈃ ?ъ쟾?먭? ?꾨즺 ?곹깭瑜??좎??섏? ?딄퀬 URL/QR遺???ㅼ떆 ?쒖옉?섍쾶 留뚮뱺??
    fun leaveExamWaitingToHome() {
        resetIdentityFlow()
        resetExamEntryFlow()
        precheckResumeViewModel.resetState()
        precheckFlowMode = PrecheckFlowMode.Standalone
        destination = TestDestination.Home
    }

    fun updateCurrentDeviceStatus(code: String, onSuccess: () -> Unit = {}) {
        val session = examEntrySession
        val deviceId = session?.deviceId

        if (session == null || deviceId == null || isMockExamEntry || session.accessToken.isBlank()) {
            onSuccess()
            return
        }

        deviceStatusViewModel.updateDeviceStatus(
            accessToken = session.accessToken,
            deviceId = deviceId,
            code = code,
            onSuccess = onSuccess,
        )
    }

    fun markExamPaused() {
        if (hasSentDevPau || hasSentDevCmp) return

        hasSentDevPau = true
        hasSentDevCon = false
        updateCurrentDeviceStatus(code = "DEV_PAU")
    }

    fun finishExamDueToAppExit() {
        if (destination != TestDestination.ExamMain || hasSentDevCmp) return

        examEndReason = ExamEndReason.AppExited.name
        heartbeatViewModel.stopHeartbeat()
        destination = TestDestination.ExamEnd
    }

    fun markExamConnected() {
        if (hasSentDevCmp || hasSentDevCon) return

        val shouldReconnect =
            hasSentDevPau || deviceStatusUiState.lastSentCode == "DEV_DIS"

        if (!shouldReconnect) return

        hasSentDevCon = true
        updateCurrentDeviceStatus(
            code = "DEV_CON",
            onSuccess = {
                hasSentDevPau = false
            },
        )
    }

    fun markExamCompleted(onSuccess: () -> Unit = {}) {
        if (hasSentDevCmp) {
            onSuccess()
            return
        }

        hasSentDevCmp = true
        updateCurrentDeviceStatus(
            code = "DEV_CMP",
            onSuccess = onSuccess,
        )
    }

    fun startMockExamEntry() {
        precheckFlowMode = PrecheckFlowMode.ExamEntry
        isMockExamEntry = true
        enteredAccessUrl = "mock-access-url"
        enteredPinCode = "000000"
        deviceCheckPassed = false
        identityPassed = false
        scheduledStartMillis = 0L
        ExamEntrySessionStore.save(
            ExamEntrySession(
                accessToken = "mock-exam-entry-token",
                examineeId = 9999,
                examId = 9999,
                examTitle = "Mock Test Exam",
                scheduledStart = "2099-01-01T09:00:00",
                scheduledEnd = "2099-01-01T10:00:00"
            )
        )
        examEntryLoginViewModel.clearError()
        deviceCheckApiViewModel.clearError()
        destination = TestDestination.DeviceCheck
    }

    fun openExamEntryPinInput(accessUrl: String) {
        precheckFlowMode = PrecheckFlowMode.ExamEntry
        resetExamEntryFlow()
        enteredAccessUrl = accessUrl
        destination = TestDestination.ExamPinInput
    }

    LaunchedEffect(deepLinkUrl) {
        if (deepLinkUrl.isNullOrBlank()) return@LaunchedEffect

        AccessUrlParser.parse(deepLinkUrl).onSuccess { accessUrl ->
            openExamEntryPinInput(accessUrl)
        }
    }

    fun parseScheduledStartMillis(scheduledStart: String): Long? {
        return runCatching {
            OffsetDateTime.parse(scheduledStart).toInstant().toEpochMilli()
        }.recoverCatching {
            LocalDateTime.parse(scheduledStart)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
        }.getOrNull()
    }

    fun moveToExamByScheduledStart(session: ExamEntrySession) {
        val startMillis = parseScheduledStartMillis(session.scheduledStart) ?: return

        // 시험 시작 시간이 지나도 실제 시작 신호 전까지는 대기 화면에 머문다.
        scheduledStartMillis = startMillis
        destination = TestDestination.ExamWaiting
    }

    fun startHeartbeatForCurrentExam() {
        val session = examEntrySession
        val deviceId = session?.deviceId

        if (
            session == null ||
            deviceId == null ||
            isMockExamEntry ||
            session.accessToken.isBlank()
        ) {
            return
        }

        heartbeatViewModel.startHeartbeat(
            accessToken = session.accessToken,
            deviceId = deviceId,
        )
    }

    val resumeExamAction: () -> Unit = {
        val session = examEntrySession
        if (session != null) {
            moveToExamByScheduledStart(session)
        }
    }

    val shouldKeepExamSseConnected = remember(
        destination,
        precheckFlowMode,
        isMockExamEntry,
        examEntrySession?.accessToken,
        examEntrySession?.examId
    ) {
        precheckFlowMode == PrecheckFlowMode.ExamEntry &&
            !isMockExamEntry &&
            examEntrySession?.accessToken?.isNotBlank() == true &&
            (examEntrySession?.examId ?: -1) > 0 &&
            (
                destination == TestDestination.ExamWaiting ||
                    destination == TestDestination.ExamMain
                )
    }

    LaunchedEffect(
        shouldKeepExamSseConnected,
        destination,
        examEntrySession?.examId,
    ) {
        Log.d(
            EXAM_FLOW_TAG,
            "shouldKeepExamSseConnected=$shouldKeepExamSseConnected destination=$destination examId=${examEntrySession?.examId}",
        )
    }

    // ?덈뱶濡쒖씠????理쒓렐 ?깆쑝濡?鍮좎???寃쎌슦?먮뒗 ?앹뾽???꾩슱 ???놁쑝誘濡?利됱떆 ?湲??몄뀡??珥덇린?뷀븳??
    DisposableEffect(destination, context) {
        val lifecycleOwner = context as? LifecycleOwner
        if (lifecycleOwner == null || destination != TestDestination.ExamWaiting) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_STOP && destination == TestDestination.ExamWaiting) {
                    leaveExamWaitingToHome()
                }
            }

            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    DisposableEffect(
        shouldKeepExamSseConnected,
        examEntrySession?.accessToken,
        examEntrySession?.examId,
    ) {
        if (!shouldKeepExamSseConnected) {
            examSseManager.stop()
            onDispose { }
        } else {
            val session = examEntrySession

            if (session == null || session.accessToken.isBlank() || session.examId <= 0) {
                examSseManager.stop()
                onDispose { }
            } else {
                // 시험 대기/진행 구간에서만 SSE를 유지한다.
                // manager 가 끊김 감지와 3초 내 재연결을 담당하고,
                // 화면은 실제 시험 이벤트에만 반응한다.
                examSseManager.start(
                    accessToken = session.accessToken,
                    examId = session.examId,
                    listener = object : ExamSseManager.Listener {
                        override fun onOpen() = Unit

                        override fun onEvent(event: ExamSseEvent) {
                            when (event) {
                                // 재연결 직후 BE 가 보내는 현재 examStatus 로 누락된 이벤트를 복구한다.
                                is ExamSseEvent.Connected -> when (event.examStatus) {
                                    "EXM_PRG" -> {
                                        startHeartbeatForCurrentExam()
                                        destination = TestDestination.ExamMain
                                    }
                                    "EXM_CMP" -> {
                                        heartbeatViewModel.stopHeartbeat()
                                        destination = TestDestination.ExamEnd
                                    }
                                    "EXM_CAN" -> {
                                        heartbeatViewModel.stopHeartbeat()
                                        resetIdentityFlow()
                                        resetExamEntryFlow()
                                        precheckResumeViewModel.resetState()
                                        precheckFlowMode = PrecheckFlowMode.Standalone
                                        destination = TestDestination.Home
                                    }
                                    else -> Unit
                                }

                                is ExamSseEvent.ExamStarted -> {
                                    startHeartbeatForCurrentExam()
                                    destination = TestDestination.ExamMain
                                }

                                is ExamSseEvent.ExamCompleted -> {
                                    examEndReason = ExamEndReason.Completed.name
                                    heartbeatViewModel.stopHeartbeat()
                                    destination = TestDestination.ExamEnd
                                }

                                is ExamSseEvent.ExamCancelled -> {
                                    heartbeatViewModel.stopHeartbeat()
                                    resetIdentityFlow()
                                    resetExamEntryFlow()
                                    precheckResumeViewModel.resetState()
                                    precheckFlowMode = PrecheckFlowMode.Standalone
                                    destination = TestDestination.Home
                                }
                            }
                        }

                        override fun onError(throwable: Throwable) {
                            Log.w(
                                EXAM_FLOW_TAG,
                                "SSE error examId=${session.examId} message=${throwable.message}",
                                throwable,
                            )
                        }

                        override fun onClosed() {
                            Log.d(EXAM_FLOW_TAG, "SSE closed examId=${session.examId}")
                        }

                        override fun onConnectionStateChanged(state: ExamSseConnectionState) {
                            Log.d(EXAM_FLOW_TAG, "SSE state=$state examId=${session.examId}")
                        }
                    }
                )

                onDispose {
                    examSseManager.stop()
                }
            }
        }
    }

    LaunchedEffect(destination, examEntrySession?.deviceId, examEntrySession?.accessToken) {
        // EXAM_STARTED 吏곹썑肉??꾨땲?? ?대? ?쒖옉???쒗뿕?쇰줈 諛붾줈 ExamMain ???ㅼ뼱??寃쎌슦??heartbeat 瑜?蹂댁옣?쒕떎.
        if (destination == TestDestination.ExamMain) {
            startHeartbeatForCurrentExam()
        } else if (
            destination != TestDestination.ExamWaiting &&
            destination != TestDestination.ExamMain
        ) {
            heartbeatViewModel.stopHeartbeat()
        }
    }

    DisposableEffect(destination, context) {
        val lifecycleOwner = context as? LifecycleOwner
        if (lifecycleOwner == null || destination != TestDestination.ExamMain) {
            onDispose { }
        } else {
            val observer = LifecycleEventObserver { _, event ->
                if (destination != TestDestination.ExamMain) return@LifecycleEventObserver

                when (event) {
                    Lifecycle.Event.ON_START -> markExamConnected()
                    Lifecycle.Event.ON_STOP -> finishExamDueToAppExit()
                    else -> Unit
                }
            }

            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }
    }

    LaunchedEffect(destination, examEntrySession?.deviceId) {
        if (destination == TestDestination.ExamEnd) {
            markExamCompleted()
        }
    }

    BackHandler(enabled = destination != rootDestination) {
        when (destination) {
            // release 鍮뚮뱶??root=Home ????遺꾧린 誘몃룄??(BackHandler disabled).
            // debug 鍮뚮뱶??root=Launcher ??Home ?먯꽌 ?ㅻ줈媛硫?Launcher.
            TestDestination.Home -> destination = TestDestination.Launcher
            // DeviceCheck ???쒗뿕 ?쒖옉?먯꽌 pin ?낅젰?쇰줈 ?ㅼ뼱媛怨?
            // ?⑤룆 ?먭??먯꽌???덉쑝濡?醫낅즺?섎룄濡?
            TestDestination.DeviceCheck -> {
                destination = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                    TestDestination.ExamPinInput
                } else {
                    TestDestination.Home
                }
            }
            TestDestination.IdentityCapture -> {
                resetIdentityFlow()
                resetExamEntryFlow()
                destination = TestDestination.Home
            }
            TestDestination.OcrResult -> destination = TestDestination.IdentityCapture
            TestDestination.FaceVerification -> destination = TestDestination.OcrResult
            TestDestination.FaceVerificationSuccess -> destination = TestDestination.FaceVerification
            TestDestination.EnvironmentCapture -> destination = TestDestination.Home
            TestDestination.CameraSetting -> destination = TestDestination.Home
            TestDestination.ExamWaiting -> destination = TestDestination.CameraSetting
            TestDestination.ExamQr -> destination = TestDestination.Home
            TestDestination.ExamPinInput -> {
                examEntryLoginViewModel.clearError()
                destination = TestDestination.ExamQr
            }
            // Mock E2E 吏꾩엯? entry chain ??嫄대꼫?곕?濡?ExamPinInput ?쇰줈 ?뚯븘媛硫???????Launcher 濡?
            TestDestination.ExamMain -> {
                destination = if (isMockFullFlow) TestDestination.Launcher else TestDestination.ExamPinInput
            }
            TestDestination.ExamEnd -> {
                destination = if (isMockFullFlow) TestDestination.Launcher else TestDestination.Home
                isMockFullFlow = false
            }
            TestDestination.MonitoringGate -> destination = TestDestination.Launcher
            TestDestination.Monitoring -> destination = TestDestination.Launcher
            TestDestination.VlmTest -> destination = TestDestination.Launcher
            TestDestination.FaceBlurTest -> destination = TestDestination.Launcher
            TestDestination.ProctoringPipelineTest -> destination = TestDestination.Launcher
            TestDestination.ObjectDetectionTest -> destination = TestDestination.Launcher
            TestDestination.Launcher -> Unit
        }
    }

    Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
        ) {
            when (destination) {
                TestDestination.Launcher -> {
                    val identityViewModel: IdentityVerificationViewModel = viewModel()
                    LauncherScreen(
                        onHomeClick = { destination = TestDestination.Home },
                        // pin ?낅젰? ?쒗뿕 ?쒖옉 ?뚮줈???쒖옉?쇰줈 ?↔퀬 ?쒗뿕 ?낆옣 紐⑤뱶濡?吏꾩엯(ExamEntry)
                        onPinInputClick = {
                            precheckFlowMode = PrecheckFlowMode.ExamEntry
                            resetExamEntryFlow()
                            destination = TestDestination.ExamQr
                        },
                        // ?⑤룆 ?먭?? ?⑤룆 ?먭? 紐⑤뱶濡?吏꾩엯(Standalone)
                        onDeviceCheckClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.DeviceCheck
                        },
                        onMonitoringClick = { destination = TestDestination.MonitoringGate },
                        onVlmTestClick = { destination = TestDestination.VlmTest },
                        onFaceBlurTestClick = { destination = TestDestination.FaceBlurTest },
                        onProctoringPipelineTestClick = { destination = TestDestination.ProctoringPipelineTest },
                        onObjectDetectionTestClick = { destination = TestDestination.ObjectDetectionTest },
                        // ?좊텇利??뚯뒪???붾㈃? ?⑤룆 ?먭?怨?媛숈븘??standalone 紐⑤뱶濡?吏꾩엯.
                        onIdentityTestClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            resetIdentityFlow()
                            destination = TestDestination.IdentityCapture
                        },
                        // entry ?④퀎 嫄대꼫?곌퀬 ExamMain ??ExamEnd 留?鍮좊Ⅴ寃?寃利?
                        // proctoringDebugMode=true ???붾쾭洹??ㅻ쾭?덉씠/移대찓???꾪솚 ?몄텧.
                        onMockFullFlowClick = {
                            isMockFullFlow = true
                            destination = TestDestination.ExamMain
                        }
                    )
                }

                TestDestination.Home -> {
                    LaunchedEffect(
                        destination,
                        precheckFlowMode,
                        examEntrySession?.accessToken,
                        examEntrySession?.deviceId
                    ) {
                        val session = examEntrySession

                        if (
                            precheckFlowMode != PrecheckFlowMode.ExamEntry ||
                            isMockExamEntry ||
                            session == null ||
                            session.accessToken.isBlank() ||
                            session.deviceId == null
                        ) {
                            precheckResumeViewModel.resetState()
                            return@LaunchedEffect
                        }

                        precheckResumeViewModel.getPrecheck(
                            accessToken = session.accessToken,
                            deviceId = session.deviceId!!,
                            onResetRequired = {
                                resetIdentityFlow()
                                resetExamEntryFlow()
                                precheckFlowMode = PrecheckFlowMode.Standalone
                            }
                        )
                    }

                    HomeScreen(
                        modifier = Modifier.fillMaxSize(),
                        onExamStartClick = {
                            // ?쒗뿕 ?쒖옉?섍린???쒕쾭 ?곕룞??遺숇뒗 怨듭떇 ?낆옣 ?뚮줈?곗쓽 ?쒖옉?먯씠??
                            // ?댄썑 ?ъ쟾?먭? ?붾㈃?ㅼ? ??mode瑜?蹂닿퀬 ?곗뇙 ?대룞 ?뺤콉??遺꾧린?쒕떎.
                            precheckFlowMode = PrecheckFlowMode.ExamEntry
                            resetExamEntryFlow()
                            destination = TestDestination.ExamQr
                        },
                        showResumeExamButton = precheckResumeUiState.isResumeAvailable,
                        onResumeExamClick = resumeExamAction,
                        onDeviceCheckClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.DeviceCheck
                        },
                        // ?좊텇利??쇨뎬 ?먭????⑤룆 ?ㅽ뻾?쒖뿉???쒗뿕 ?낆옣 ?뚮줈?곕옉 遺꾨━?쒕떎.
                        onIdentityCardClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            resetIdentityFlow()
                            destination = TestDestination.IdentityCapture
                        },
                        // ?덉쓽 二쇰? ?섍꼍 珥ъ쁺 移대뱶 ?대┃ ???섍꼍 ?먭? ?붾㈃?쇰줈 ?대룞?쒕떎.
                        onEnvironmentClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.EnvironmentCapture
                        },
                        // 移대찓???명똿 ?⑤룆 ?먭? ?ㅽ뻾
                        onCameraSettingClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.CameraSetting
                        }
                    )
                }

                TestDestination.DeviceCheck -> {
                    val currentSession = examEntrySession
                    val appVersionName = remember(context) {
                        context.packageManager.getPackageInfo(context.packageName, 0).versionName
                            ?: "unknown"
                    }

                    LaunchedEffect(
                        precheckFlowMode,
                        isMockExamEntry,
                        currentSession?.accessToken,
                        currentSession?.deviceId
                    ) {
                        if (
                            precheckFlowMode == PrecheckFlowMode.ExamEntry &&
                            !isMockExamEntry &&
                            currentSession?.accessToken?.isNotBlank() == true &&
                            currentSession.deviceId == null
                        ) {
                            deviceCheckApiViewModel.ensureDeviceRegistered(
                                accessToken = currentSession.accessToken,
                                deviceModel = Build.MODEL.orEmpty(),
                                osVersion = Build.VERSION.RELEASE.orEmpty(),
                                appVersion = appVersionName,
                                deviceInfo = mapOf(
                                    "manufacturer" to Build.MANUFACTURER.orEmpty(),
                                    "brand" to Build.BRAND.orEmpty(),
                                    "sdkInt" to Build.VERSION.SDK_INT
            )
        )
    }

                    }
                    DeviceCheckScreen(
                        modifier = Modifier.fillMaxSize(),
                        completeButtonText = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                            "신분증 촬영 하기"
                        } else {
                            "점검 완료"
                        },
                        isRegistering = precheckFlowMode == PrecheckFlowMode.ExamEntry &&
                            !isMockExamEntry &&
                            deviceCheckApiUiState.isRegistering,
                        isSavingBatteryPrecheck = precheckFlowMode == PrecheckFlowMode.ExamEntry &&
                            !isMockExamEntry &&
                            deviceCheckApiUiState.isSavingBatteryPrecheck,
                        errorMessage = if (precheckFlowMode == PrecheckFlowMode.ExamEntry && !isMockExamEntry) {
                            deviceCheckApiUiState.errorMessage
                        } else {
                            null
                        },

                        // ?ㅻ줈媛湲?踰꾪듉??ExamEntry ??PIN ?낅젰. Stanclone? Home?쇰줈 ?대룞
                        onBack = {
                            destination = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                TestDestination.ExamPinInput
                            } else {
                                TestDestination.Home
                            }
                        },

                        // ?쒗뿕 ?쒖옉?먯꽌??湲곌린 ?먭? ???꾨즺???좊텇利??몄쬆 ?섏씠吏濡?
                        // ?⑤룆 ?먭????덉쑝濡??대룞
                        onCompleteClick = { deviceCheckResult ->
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                if (isMockExamEntry) {
                                    deviceCheckPassed = true
                                    resetIdentityFlow()
                                    destination = TestDestination.IdentityCapture
                                    return@DeviceCheckScreen
                                }
                                if (
                                    deviceCheckApiUiState.isRegistering ||
                                    deviceCheckApiUiState.isSavingBatteryPrecheck
                                ) {
                                    return@DeviceCheckScreen
                                }
                                val session = currentSession ?: return@DeviceCheckScreen
                                val deviceId = session.deviceId ?: return@DeviceCheckScreen
                                deviceCheckApiViewModel.saveBatteryPrecheck(
                                    accessToken = session.accessToken,
                                    deviceId = deviceId,
                                    result = deviceCheckResult
                                ) {
                                    deviceCheckPassed = true
                                    resetIdentityFlow()
                                    destination = TestDestination.IdentityCapture
                                }
                            } else {
                                destination = TestDestination.Home
                            }
                        },
                        onRetryRegistration = {
                            val session = currentSession ?: return@DeviceCheckScreen
                            // 媛쒕퀎 ?먭?? ?쒕쾭 ?먯젙 ?놁씠 ocr 寃곌낵 ?뺤씤 ??湲곗〈 ?먮쫫?濡?吏꾪뻾.
                            if (
                                precheckFlowMode != PrecheckFlowMode.ExamEntry ||
                                isMockExamEntry ||
                                session.accessToken.isBlank()
                            ) {
                                return@DeviceCheckScreen
                            }
                            deviceCheckApiViewModel.ensureDeviceRegistered(
                                accessToken = session.accessToken,
                                deviceModel = Build.MODEL.orEmpty(),
                                osVersion = Build.VERSION.RELEASE.orEmpty(),
                                appVersion = appVersionName,
                                deviceInfo = mapOf(
                                    "manufacturer" to Build.MANUFACTURER.orEmpty(),
                                    "brand" to Build.BRAND.orEmpty(),
                                    "sdkInt" to Build.VERSION.SDK_INT
                                )
                            )
                        }
                    )
                }

                TestDestination.IdentityCapture -> {
                    val identityViewModel: IdentityVerificationViewModel = viewModel()
                    IdentityVerificationRoute(

                        // ?좊텇利?珥ъ쁺?먯꽌 ?댄깉?섎㈃ ?몄쬆 ?곹깭 踰꾨━湲?
                        // ?쒗뿕 ?낆옣?쒖뿉???낆옣 ?곹깭源뚯? 珥덇린??
                        onBackClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        // ?덉쑝濡??섍?硫??몄쬆 ?곹깭 踰꾨━湲?
                        // ?쒗뿕 ?낆옣 以묒뿉??qr, url ?낅젰?곹깭??珥덇린??
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },
                        onCaptureDone = {
                            val state = identityViewModel.uiState.value
                            verifiedName = state.ocrName.takeIf { it.isNotBlank() } ?: "이름 미인식"
                            verifiedBirthDate = state.ocrResidentIdMasked.takeIf { it.isNotBlank() } ?: "000000"
                            destination = TestDestination.OcrResult
                        },
                        resetSignal = identityResetSignal,
                        viewModel = identityViewModel
                    )
                }

                TestDestination.OcrResult -> {
                    val identityViewModel: IdentityVerificationViewModel = viewModel()
                    val identityPrecheckViewModel: IdentityPrecheckViewModel = viewModel()
                    val identityPrecheckUiState by identityPrecheckViewModel.uiState.collectAsState()
                    val state = identityViewModel.uiState.value
                    val ocrName = state.ocrName.ifBlank { verifiedName }
                    OcrResultRoute(
                        ocrName = ocrName,
                        ocrBirth = state.ocrResidentIdMasked.ifBlank { verifiedBirthDate },
                        latencyMs = state.latencyMs,
                        isLoading = identityPrecheckUiState.isSaving,
                        errorMessage = identityPrecheckUiState.errorMessage,
                        onBackClick = { destination = TestDestination.IdentityCapture },

                        // ?쒗뿕 ?낆옣?쇰븣 ?덉쑝濡??섍?硫??낆옣 ?뚮줈?곕????쒖옉?섍린 ?꾪빐 珥덇린??
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },
                        onRetakeClick = {
                            identityPrecheckViewModel.clearError()
                            identityViewModel.resetOcr()
                            destination = TestDestination.IdentityCapture
                        },
                        onNextClick = {
                            identityPrecheckViewModel.clearError()

                            if (precheckFlowMode != PrecheckFlowMode.ExamEntry) {
                                destination = TestDestination.FaceVerification
                                return@OcrResultRoute
                            }

                            if (ocrName.isBlank()) {
                                identityPrecheckViewModel.showError(
                                    "?대쫫???몄떇?섏? 紐삵뻽?듬땲?? ?ㅼ떆 珥ъ쁺?댁＜?몄슂."
                                )
                                return@OcrResultRoute
                            }

                            val session = examEntrySession
                            val deviceId = session?.deviceId
                            if (session?.accessToken.isNullOrBlank() || deviceId == null) {
                                identityPrecheckViewModel.showError(
                                    "蹂몄씤 ?뺤씤???꾩슂???쒗뿕 ?뺣낫媛 ?놁뒿?덈떎. ?ㅼ떆 ?낆옣?댁＜?몄슂."
                                )
                                return@OcrResultRoute
                            }

                            // ?ㅼ젣 ?쒗뿕 ?낆옣?먯꽌??ocr  ?대쫫???쒕쾭濡?蹂대궡怨?
                            // ?쒕쾭媛 ?묒떆???대쫫怨?鍮꾧탳??寃곌낵濡쒕쭔 ?ㅼ쓬 ?④퀎 ?대룞 寃곗젙
                            identityPrecheckViewModel.saveIdentityPrecheck(
                                accessToken = session.accessToken,
                                deviceId = deviceId,
                                extractedName = ocrName
                            ) {
                                destination = TestDestination.FaceVerification
                            }
                        },
                    )
                }

                TestDestination.FaceVerification -> {
                    FaceVerificationRoute(
                        onBackClick = { destination = TestDestination.OcrResult },

                        // ?쇨뎬 ?몄떇 以??덉쑝濡??섍?硫??낆옣 ?뚮줈?곕????쒖옉?섍린 ?꾪빐 珥덇린??
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },
                        onSuccess = { isMatched ->
                            verifiedFaceMatched = isMatched
                            destination = TestDestination.FaceVerificationSuccess
                        },
                    )
                }

                TestDestination.FaceVerificationSuccess -> {
                    FaceVerificationSuccessScreen(
                        name = verifiedName,
                        birthDate = verifiedBirthDate,
                        isMatched = verifiedFaceMatched,

                        // ?쒗뿕 ?낆옣 怨쇱젙?먯꽌 ?쇨뎬 ?몄쬆 ?깃났???ㅼ쓬 ?④쾶, ?ㅽ뙣???ъ씤利?踰꾪듉
                        // ?⑤룆 ?먭??먯꽌???덉쑝濡??대룞
                        actionButtonText = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                            if (verifiedFaceMatched) "다음 단계로" else "다시 인증하기"
                        } else {
                            "홈으로"
                        },
                        onBackClick = { destination = TestDestination.FaceVerification },

                        // ?좊텇利?- ?쇨뎬 ?몄쬆 ?깃났 ??mode ???곕씪 ?숈옉 ?ㅻ쫫
                        // ?쒗뿕 ?낆옣?쒖뿉???섍꼍 ?먭??쇰줈
                        // ?⑤룆 ?먭??먯꽌???덉쑝濡??대룞
                        onHomeClick = {
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                if (verifiedFaceMatched) {
                                    identityPassed = true
                                    destination = TestDestination.EnvironmentCapture
                                } else {
                                    destination = TestDestination.FaceVerification
                                }
                            } else {
                                resetIdentityFlow()
                                destination = TestDestination.Home
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                TestDestination.EnvironmentCapture -> {
                    EnvironmentCaptureRoute(

                        // ?쒗뿕 ?낆옣 以??섍꼍 ?먭? 以묐떒???쒗뿕 ?낆옣 ?곹깭 珥덇린??
                        // ?⑤룆 ?먭? 醫낅즺?쒕뒗 洹몃깷 ?덉쑝濡??대룞.
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        // ?섍꼍 ?먭? ?꾨즺
                        // ?쒗뿕 ?낆옣 : PATCH environment ???깃났 ??移대찓???명똿?쇰줈 ?대룞
                        // ?⑤룆 寃??: ?덉쑝濡?利됱떆 ?대룞 (API ?몄텧 ?놁쓬)
                        onCompletedHomeClick = {
                            val nextDest = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                TestDestination.CameraSetting
                            } else {
                                TestDestination.Home
                            }

                            val session = examEntrySession

                            // Standalone ?먮뒗 ?몄뀡 誘몃낫????API ?ㅽ궢?섍퀬 利됱떆 ?쇱슦??
                            if (
                                precheckFlowMode != PrecheckFlowMode.ExamEntry ||
                                session == null ||
                                session.accessToken.isBlank() ||
                                session.deviceId == null
                            ) {
                                destination = nextDest
                                return@EnvironmentCaptureRoute
                            }

                            // ExamEntry ???섍꼍 ?먭? 寃곌낵 ??????ㅼ쓬 ?④퀎 ?대룞.
                            environmentPrecheckViewModel.saveEnvironmentPrecheck(
                                accessToken = session.accessToken,
                                deviceId = session.deviceId!!
                            ) {
                                destination = nextDest
                            }
                        },
                        precheckUiState = environmentPrecheckUiState,
                        onPrecheckErrorDismiss = environmentPrecheckViewModel::clearError,
                    )
                }

                TestDestination.CameraSetting -> {
                    CameraSettingRoute(

                        // ?쒗뿕 ?낆옣 以?移대찓???명똿?먯꽌 ?섍?硫??낆옣 愿???곹깭 珥덇린??
                        // ?⑤룆 ?먭? 醫낅즺?쒕뒗 洹몃깷 ?덉쑝濡??대룞
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        //  ?쒗뿕 ?낆옣 : PATCH camera ???깃났 ???쒗뿕 ?낆옣 ?湲??붾㈃?쇰줈 ?대룞
                        //  ?⑤룆 ?먭? : ?덉쑝濡?利됱떆 ?대룞 (API ?몄텧 ?놁쓬)
                        onCompletedHomeClick = {
                            val goToNext: () -> Unit = {
                                if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                    examEntrySession?.let(::moveToExamByScheduledStart)
                                } else {
                                    destination = TestDestination.Home
                                }
                            }

                            val session = examEntrySession

                            // Standalone ?먮뒗 ?몄뀡 誘몃낫????API ?ㅽ궢?섍퀬 利됱떆 ?쇱슦??
                            if (
                                precheckFlowMode != PrecheckFlowMode.ExamEntry ||
                                session == null ||
                                session.accessToken.isBlank() ||
                                session.deviceId == null
                            ) {
                                goToNext()
                                return@CameraSettingRoute
                            }

                            // ExamEntry ??移대찓???꾩튂 ?먭? PATCH ?깃났 ?? AI delegate PATCH 瑜?fire-and-forget ?쇰줈 ?꾩넚.
                            // ObjectDetector.setup() ??NPU?묰PU?묬PU fallback ???ㅼ젣 寃곌낵媛믪쓣 洹몃?濡??꾨떖.
                            // AI delegate ???ㅽ뙣?대룄 ?ъ슜???먮쫫??留됱? ?딅뒗??(ViewModel ?대??먯꽌 濡쒓렇留??④?).
                            cameraPrecheckViewModel.saveCameraPrecheck(
                                accessToken = session.accessToken,
                                deviceId = session.deviceId!!
                            ) {
                                aiDelegateViewModel.updateAiDelegate(ObjectDetector.latestDelegate)
                                goToNext()
                            }
                        }
                    )
                }

                TestDestination.ExamWaiting -> {
                    ExamWaitingScreen(
                        modifier = Modifier.fillMaxSize(),
                        scheduledStartMillis = scheduledStartMillis,
                        onHomeClick = {
                            leaveExamWaitingToHome()
                        }
                    )
                }

                TestDestination.ExamQr -> {
                    QrRegistrationScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { destination = TestDestination.Home },
                        onQrScanned = { accessUrl ->
                            examEntryLoginViewModel.clearError()
                            openExamEntryPinInput(accessUrl)
                        }
                    )
                }

                TestDestination.ExamPinInput -> {
                    AnviPinInputScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = {
                            examEntryLoginViewModel.clearError()
                            destination = TestDestination.ExamQr
                        },
                        errorCode = examEntryLoginUiState.errorCode,
                        errorMessage = examEntryLoginUiState.errorMessage,
                        isLoading = examEntryLoginUiState.isLoading,
                        showMockEntryButton = isDebugBuild,
                        onMockEntryClick = { startMockExamEntry() },
                        onBlockedHome = {
                            examEntryLoginViewModel.clearError()
                            examEntryLoginViewModel.clearSession()
                            resetIdentityFlow()
                            resetExamEntryFlow()
                            destination = TestDestination.Home
                        },
                        onEnterExamClick = { pinCode ->
                            isMockExamEntry = false
                            enteredPinCode = pinCode
                            examEntryLoginViewModel.login(
                                accessUrl = enteredAccessUrl,
                                pinCode = pinCode
                            ) {
                                destination = TestDestination.DeviceCheck
                            }
                        }
                    )
                }

                TestDestination.ExamMain -> {
                    ExamMainScreen(
                        modifier = Modifier.fillMaxSize(),
                        onEndExamClick = {
                            examEndReason = ExamEndReason.Completed.name
                            destination = TestDestination.ExamEnd
                        },
                        // Mock E2E 吏꾩엯 ?쒖뿉留??붾쾭洹??ㅻ쾭?덉씠 + 移대찓???꾪솚 ?몄텧
                        proctoringDebugMode = isMockFullFlow,
                    )
                }

                TestDestination.ExamEnd -> {
                    ExamEndScreen(
                        modifier = Modifier.fillMaxSize(),
                        message = if (examEndReason == ExamEndReason.AppExited.name) {
                            "시험 중 앱을 이탈하여 응시가 종료되었습니다."
                        } else {
                            "응시가 종료되었습니다."
                        },
                        onHomeClick = {
                            resetIdentityFlow()
                            resetExamEntryFlow()
                            destination = if (isMockFullFlow) TestDestination.Launcher else TestDestination.Home
                            isMockFullFlow = false
                        }
                    )
                }

                TestDestination.MonitoringGate -> ScreenContainer(
                    title = "MonitoringGate",
                    onBack = { destination = TestDestination.Launcher },
                ) {
                    MonitoringGateScreen(
                        modifier = Modifier.fillMaxSize(),
                        onReady = { destination = TestDestination.Monitoring },
                    )
                }

                TestDestination.Monitoring -> ScreenContainer(
                    title = "MonitoringScreen",
                    onBack = { destination = TestDestination.Launcher },
                ) {
                    MonitoringScreen(modifier = Modifier.fillMaxSize())
                }

                TestDestination.VlmTest -> ScreenContainer(
                    title = "VlmTestScreen",
                    onBack = { destination = TestDestination.Launcher },
                ) {
                    VlmTestScreen()
                }

                TestDestination.FaceBlurTest -> {
                    FaceBlurTestScreen(
                        onBack = { destination = TestDestination.Launcher },
                    )
                }

                TestDestination.ProctoringPipelineTest -> {
                    ProctoringPipelineTestScreen(
                        onBack = { destination = TestDestination.Launcher },
                    )
                }

                TestDestination.ObjectDetectionTest -> {
                    ObjectDetectionTestScreen(
                        onBack = { destination = TestDestination.Launcher },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonitoringGateScreen(
    modifier: Modifier = Modifier,
    onReady: () -> Unit,
) {
    val context = LocalContext.current
    var isModelReady by remember {
        val file = File(context.filesDir, "gemma-4-E2B-it.litertlm")
        mutableStateOf(file.exists() && file.length() > 2_000_000_000L)
    }
    var downloadProgress by remember { mutableStateOf(0) }
    var isDownloading by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(isModelReady) {
        if (isModelReady) {
            onReady()
        }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        if (isModelReady) {
            Text("모델 확인 완료")
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("AI 모델(2.5GB) 다운로드가 필요합니다")
                Spacer(modifier = Modifier.height(16.dp))

                if (isDownloading) {
                    LinearProgressIndicator(
                        progress = { downloadProgress / 100f },
                        modifier = Modifier.fillMaxWidth(0.7f),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("다운로드 중... $downloadProgress%")
                } else {
                    Button(
                        onClick = {
                            isDownloading = true
                            scope.launch {
                                val success = ModelDownloader.downloadModel(context) { progress ->
                                    downloadProgress = progress
                                }
                                if (success) {
                                    isModelReady = true
                                }
                                isDownloading = false
                            }
                        },
                    ) {
                        Text("모델 다운로드 시작")
                    }
                }
            }
        }
    }
}

@Composable
private fun LauncherScreen(
    onHomeClick: () -> Unit,
    onPinInputClick: () -> Unit,
    onDeviceCheckClick: () -> Unit,
    onMonitoringClick: () -> Unit,
    onVlmTestClick: () -> Unit,
    onFaceBlurTestClick: () -> Unit,
    onProctoringPipelineTestClick: () -> Unit,
    onObjectDetectionTestClick: () -> Unit,
    onIdentityTestClick: () -> Unit,
    onMockFullFlowClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(AppSpacing.xxxl)
            .statusBarsPadding(),
    ) {
        Text(
            text = "ANVI Test Launcher",
            style = MaterialTheme.typography.headlineMedium,
        )
        Spacer(modifier = Modifier.height(AppSpacing.md))
        Text(
            text = "실행할 화면을 선택하세요",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(modifier = Modifier.height(AppSpacing.xxxl))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(AppSpacing.lg)) {
                // ?꾩껜 ?쒗뿕 吏꾪뻾(ExamMain ??ExamEnd) E2E mock ???붾쾭洹??ㅻ쾭?덉씠/移대찓???꾪솚 ?몄텧.
                Button(
                    onClick = onMockFullFlowClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("전체 시험 진행 (Mock E2E)")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(
                    onClick = onHomeClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("HomeScreen")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(
                    onClick = onPinInputClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("AccessPinScreen")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(
                    onClick = onDeviceCheckClick,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("DeviceCheckScreen")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(
                    onClick = onMonitoringClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("MonitoringScreen")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(
                    onClick = onVlmTestClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("VlmTestScreen")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(
                    onClick = onFaceBlurTestClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("FaceBlurTestScreen")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(
                    onClick = onProctoringPipelineTestClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ProctoringPipelineTestScreen")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))
                Button(
                    onClick = onObjectDetectionTestClick,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ObjectDetectionTestScreen (VLM 무관)")
                }
                Spacer(modifier = Modifier.height(AppSpacing.md))

                // --- ?좊텇利??몄떇 ?뚯뒪??(OCR Only) ---
                Button(
                    onClick = { onIdentityTestClick() },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ID-CARD OCR")
                }
            }
        }
    }
}

@Composable
private fun ScreenContainer(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Box(modifier = Modifier.fillMaxSize()) {
        content()

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(AppSpacing.lg)
        ) {
            Button(onClick = onBack) {
                Text("목록으로")
            }
            Spacer(modifier = Modifier.height(AppSpacing.sm))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
            )
        }
    }
}

// VLM 紐⑤뜽??以鍮꾨릺湲??꾩뿉 ?몄텧?섎뒗 ??ㅽ겕由?寃뚯씠???붾㈃.
// 紐⑤컮??寃뚯엫??珥덇린 ?ㅼ슫濡쒕뱶 ?섏씠吏泥섎읆, 蹂??붾㈃(Home/Launcher)?쇰줈??吏꾩엯??留됰뒗??
// READY ?곹깭?먯꽌???몄텧泥섏뿉???뚮뜑留곷릺吏 ?딆쑝誘濡??ш린?먯꽌??泥섎━?섏? ?딅뒗??
@Composable
private fun LandingScreen(
    state: ModelPreloader.State,
    progress: Int,
    onSkip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        color = AppColors.surface,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(AppSpacing.xxxl),
            contentAlignment = Alignment.Center,
        ) {
            // 다운로드가 너무 오래 걸리거나 실패할 때 강제 진입할 수 있는 우회 버튼.
            // VLM 미준비 상태로 들어가므로 시험 진행 중 부정행위 판단은 동작하지 않는다.
            TextButton(
                onClick = onSkip,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = AppSpacing.xl),
            ) {
                Text(
                    text = "다운로드 건너뛰기 (VLM 감독 비활성)",
                    style = AppTypographyTokens.bodySmall,
                    color = AppColors.textSecondary,
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
            ) {
                Text(
                    text = "ANVI",
                    style = AppTypographyTokens.heroTitle,
                    color = AppColors.primary,
                )
                Text(
                    text = "AI 시험 감독 플랫폼",
                    style = AppTypographyTokens.bodySmall,
                    color = AppColors.textSecondary,
                )
                Spacer(modifier = Modifier.height(AppSpacing.xxxl))

                when (state) {
                    ModelPreloader.State.DOWNLOADING -> {
                        // drawStopIndicator = {} : Material3 1.3+ 가 진행률 바 끝에 그리는
                        // stop indicator dot 제거. 0% 일 때도 오른쪽 끝이 칠해져 보이는 시각적 노이즈 차단.
                        LinearProgressIndicator(
                            progress = { progress.coerceIn(0, 100) / 100f },
                            modifier = Modifier.fillMaxWidth(),
                            color = AppColors.primary,
                            trackColor = AppColors.progressTrack,
                            drawStopIndicator = {},
                        )
                        Text(
                            text = "AI 감독 모델 다운로드 중... $progress%",
                            style = AppTypographyTokens.bodySmall,
                            color = AppColors.textPrimary,
                        )
                        Text(
                            text = "최초 1회 약 2.5GB 다운로드입니다.",
                            style = AppTypographyTokens.caption,
                            color = AppColors.textSecondary,
                        )
                    }
                    ModelPreloader.State.CHECKING -> {
                        LinearProgressIndicator(
                            modifier = Modifier.fillMaxWidth(),
                            color = AppColors.primary,
                            trackColor = AppColors.progressTrack,
                        )
                        Text(
                            text = "AI 감독 모델을 확인하고 있습니다",
                            style = AppTypographyTokens.bodySmall,
                            color = AppColors.textSecondary,
                        )
                    }
                    ModelPreloader.State.FAILED -> {
                        Text(
                            text = "AI 감독 모델 다운로드에 실패했습니다",
                            style = AppTypographyTokens.bodyMedium,
                            color = AppColors.errorText,
                        )
                        Text(
                            text = "네트워크를 확인해 주세요. 자동으로 다시 시도합니다.",
                            style = AppTypographyTokens.bodySmall,
                            color = AppColors.textSecondary,
                        )
                    }
                    ModelPreloader.State.READY -> Unit
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier,
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    ANVITheme {
        Greeting("Android")
    }
}
