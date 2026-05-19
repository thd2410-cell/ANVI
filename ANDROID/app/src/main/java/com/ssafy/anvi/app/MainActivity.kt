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
        // VLM 모델(약 2.5GB)이 없으면 앱 시작 시 백그라운드 다운로드를 시작한다.
        // 이미 준비되어 있으면 READY 상태로 바로 진입한다.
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

// 사전 점검이 시험 입장 흐름인지, 단독 점검인지 구분한다.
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
    // VLM 모델이 준비될 때까지는 랜딩 화면만 보여 주고 나머지 화면 진입은 막는다.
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
    // release 빌드는 Home에서 시작하고, debug 빌드만 Launcher에서 시작한다.
    val rootDestination = remember(isDebugBuild) {
        if (isDebugBuild) TestDestination.Launcher else TestDestination.Home
    }
    var destination by rememberSaveable { mutableStateOf(rootDestination) }
    // Launcher의 Mock E2E 진입 여부를 추적한다.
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
    // 현재 사전 점검이 시험 입장 흐름인지 단독 점검인지 저장한다.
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

    // ExamWaiting에서 이탈하면 입장 상태를 초기화하고 홈으로 보낸다.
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

    // 대기 화면에서 앱이 백그라운드로 가면 즉시 홈으로 되돌린다.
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
                examSseManager.start(
                    accessToken = session.accessToken,
                    examId = session.examId,
                    listener = object : ExamSseManager.Listener {
                        override fun onOpen() = Unit

                        override fun onEvent(event: ExamSseEvent) {
                            when (event) {
                                // 재연결 직후 서버가 보내는 현재 examStatus로 상태를 복구한다.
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
        // 이미 진행 중인 시험으로 바로 들어오는 경우에도 heartbeat를 보장한다.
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
            TestDestination.Home -> destination = TestDestination.Launcher
            // 시험 입장 중이면 PIN 입력으로, 단독 점검이면 홈으로 돌아간다.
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
            // Mock E2E는 Launcher로, 일반 시험은 PIN 입력으로 되돌린다.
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
                        // 시험 입장 흐름은 QR 등록부터 시작한다.
                        onPinInputClick = {
                            precheckFlowMode = PrecheckFlowMode.ExamEntry
                            resetExamEntryFlow()
                            destination = TestDestination.ExamQr
                        },
                        // 단독 기기 점검 모드로 진입한다.
                        onDeviceCheckClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.DeviceCheck
                        },
                        onMonitoringClick = { destination = TestDestination.MonitoringGate },
                        onVlmTestClick = { destination = TestDestination.VlmTest },
                        onFaceBlurTestClick = { destination = TestDestination.FaceBlurTest },
                        onProctoringPipelineTestClick = { destination = TestDestination.ProctoringPipelineTest },
                        onObjectDetectionTestClick = { destination = TestDestination.ObjectDetectionTest },
                        // 신분증 테스트는 단독 점검 모드로 진입한다.
                        onIdentityTestClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            resetIdentityFlow()
                            destination = TestDestination.IdentityCapture
                        },
                        // 시험 본 화면과 종료 화면만 빠르게 검증하는 Mock E2E 진입점이다.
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
                            // 공식 시험 입장 흐름은 QR 등록 화면부터 시작한다.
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
                        // 신분증 촬영은 시험 입장 흐름과 분리된 단독 실행 경로다.
                        onIdentityCardClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            resetIdentityFlow()
                            destination = TestDestination.IdentityCapture
                        },
                        // 홈의 주변 환경 촬영 카드에서 환경 점검 화면으로 이동한다.
                        onEnvironmentClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.EnvironmentCapture
                        },
                        // 카메라 세팅 단독 점검 화면으로 이동한다.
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

                        // 뒤로 가기는 ExamEntry면 PIN 입력, Standalone이면 홈으로 이동한다.
                        onBack = {
                            destination = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                TestDestination.ExamPinInput
                            } else {
                                TestDestination.Home
                            }
                        },

                        // 시험 입장에서는 배터리 점검 저장 후 신분증 촬영으로 이동한다.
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
                            // 세션이 유효한 경우에만 기기 등록 재시도를 수행한다.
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

                        // 신분증 촬영에서 이탈하면 인증 상태를 초기화한다.
                        onBackClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        // 홈으로 나가면 인증 상태를 초기화하고 시험 입장 상태도 함께 정리한다.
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

                        // 시험 입장 중 OCR 결과 화면에서 홈으로 나가면 입장 상태를 초기화한다.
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
                                    "이름을 인식하지 못했습니다. 다시 촬영해 주세요."
                                )
                                return@OcrResultRoute
                            }

                            val session = examEntrySession
                            val deviceId = session?.deviceId
                            if (session?.accessToken.isNullOrBlank() || deviceId == null) {
                                identityPrecheckViewModel.showError(
                                    "본인 확인에 필요한 시험 정보가 없습니다. 다시 입장해 주세요."
                                )
                                return@OcrResultRoute
                            }

                            // 시험 입장에서는 OCR 이름을 서버에 보내고 결과에 따라 다음 단계로 이동한다.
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

                        // 얼굴 인증 화면에서 홈으로 나가면 입장 상태를 초기화한다.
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

                        // 시험 입장에서는 인증 성공 시 다음 단계, 실패 시 다시 인증하기 버튼을 노출한다.
                        actionButtonText = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                            if (verifiedFaceMatched) "다음 단계로" else "다시 인증하기"
                        } else {
                            "홈으로"
                        },
                        onBackClick = { destination = TestDestination.FaceVerification },

                        // 시험 입장에서는 환경 점검으로, 단독 점검에서는 홈으로 이동한다.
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
                        nextButtonLabel = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                            "다음 단계로"
                        } else {
                            "홈으로"
                        },

                        // 시험 입장 중 환경 점검에서 이탈하면 입장 상태를 초기화한다.
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        // 시험 입장에서는 환경 점검 저장 후 카메라 세팅으로 이동한다.
                        onCompletedHomeClick = {
                            val nextDest = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                TestDestination.CameraSetting
                            } else {
                                TestDestination.Home
                            }

                            val session = examEntrySession

                            // 단독 점검은 API 호출 없이 다음 화면으로 이동한다.
                            if (
                                precheckFlowMode != PrecheckFlowMode.ExamEntry ||
                                session == null ||
                                session.accessToken.isBlank() ||
                                session.deviceId == null
                            ) {
                                destination = nextDest
                                return@EnvironmentCaptureRoute
                            }

                            // 시험 입장에서는 환경 점검 결과를 저장한 뒤 다음 단계로 이동한다.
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

                        // 시험 입장 중 카메라 세팅에서 이탈하면 입장 상태를 초기화한다.
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        // 시험 입장에서는 카메라 점검 저장 후 시험 대기 화면으로 이동한다.
                        onCompletedHomeClick = {
                            val goToNext: () -> Unit = {
                                if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                    examEntrySession?.let(::moveToExamByScheduledStart)
                                } else {
                                    destination = TestDestination.Home
                                }
                            }

                            val session = examEntrySession

                            // 단독 점검은 API 호출 없이 바로 다음 화면으로 이동한다.
                            if (
                                precheckFlowMode != PrecheckFlowMode.ExamEntry ||
                                session == null ||
                                session.accessToken.isBlank() ||
                                session.deviceId == null
                            ) {
                                goToNext()
                                return@CameraSettingRoute
                            }

                            // 카메라 점검 저장 후 AI delegate 정보는 비동기로 서버에 전송한다.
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
                        // Mock E2E 진입에서만 디버그 오버레이와 카메라 전환 버튼을 노출한다.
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
                        isAppExit = examEndReason == ExamEndReason.AppExited.name,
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
                // 전체 시험 진행 흐름을 빠르게 검증하는 Mock E2E 진입점이다.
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

                // --- 신분증 인식 테스트(OCR Only) ---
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

// VLM 모델이 준비되기 전까지 보여 주는 랜딩 화면이다.
// 모델 준비가 끝나기 전에는 Home/Launcher 등 다른 화면으로 진입하지 못하게 한다.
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
