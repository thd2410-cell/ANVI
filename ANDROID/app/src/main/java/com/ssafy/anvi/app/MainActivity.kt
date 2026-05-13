package com.ssafy.anvi.app

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Bundle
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
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.core.ai.ModelDownloader
import com.ssafy.anvi.core.ai.face.FaceReferenceStore
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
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
import com.ssafy.anvi.feature.monitoring.ui.ExamEndScreen
import com.ssafy.anvi.feature.monitoring.ui.ExamMainScreen
import com.ssafy.anvi.feature.monitoring.ui.ExamWaitingScreen
import com.ssafy.anvi.feature.monitoring.ui.MonitoringScreen
import com.ssafy.anvi.feature.entry.ui.AnviPinInputScreen
import com.ssafy.anvi.feature.entry.ui.QrRegistrationScreen
import com.ssafy.anvi.feature.entry.ui.UrlDirectInputScreen
import com.ssafy.anvi.feature.entry.util.AccessUrlParser
import com.ssafy.anvi.feature.monitoring.ui.ObjectDetectionTestScreen
import com.ssafy.anvi.feature.entry.data.session.ExamEntrySessionStore
import com.ssafy.anvi.feature.entry.model.ExamEntrySession
import com.ssafy.anvi.feature.entry.viewmodel.AiDelegateViewModel
import com.ssafy.anvi.feature.entry.viewmodel.ExamEntryLoginViewModel
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector
import com.ssafy.anvi.feature.monitoring.ui.ProctoringPipelineTestScreen
import com.ssafy.anvi.feature.monitoring.vlm_test.VlmTestScreen
import com.ssafy.anvi.feature.privacy.ui.FaceBlurTestScreen
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    private var deepLinkUrl by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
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
    ExamUrlInput,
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

// 시험 입장 과 단독 점검의 플로우 구별을 위해 별도 저장.
// ExamEntry 는 시험 입장/ Standalone 는 단독 점검,
private enum class PrecheckFlowMode {
    ExamEntry,
    Standalone,
}

@Composable
private fun MainEntryPoint(deepLinkUrl: String?) {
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
    // release 빌드는 LauncherScreen(테스트 진입로) 자체를 노출하지 않고 HomeScreen 으로 직행.
    // debug 만 LauncherScreen 으로 시작 — 이후 BackHandler 도 root 기준으로 분기.
    val rootDestination = remember(isDebugBuild) {
        if (isDebugBuild) TestDestination.Launcher else TestDestination.Home
    }
    var destination by rememberSaveable { mutableStateOf(rootDestination) }
    // Launcher 의 "전체 시험 진행 (Mock E2E)" 단축 진입 플래그.
    // true 일 때 ExamMain 은 디버그 오버레이 + 카메라 전환 버튼 노출, ExamEnd 종료는 Launcher 로 복귀.
    var isMockFullFlow by rememberSaveable { mutableStateOf(false) }
    val environmentPrecheckViewModel: EnvironmentPrecheckViewModel = viewModel()
    val environmentPrecheckUiState by environmentPrecheckViewModel.uiState.collectAsState()
    val cameraPrecheckViewModel: CameraPrecheckViewModel = viewModel()
    val cameraPrecheckUiState by cameraPrecheckViewModel.uiState.collectAsState()
    // 사용자가 시험 입장인지 단독 점검을 실행하는지 저장.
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
    var hasRequestedStartupCameraPermission by rememberSaveable { mutableStateOf(false) }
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
        examEntryLoginViewModel.clearSession()
        deviceCheckApiViewModel.clearError()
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

    BackHandler(enabled = destination != TestDestination.Launcher) {
        when (destination) {
            // release 빌드는 root=Home → 이 분기 미도달 (BackHandler disabled).
            // debug 빌드는 root=Launcher → Home 에서 뒤로가면 Launcher.
            TestDestination.Home -> destination = TestDestination.Launcher
            // DeviceCheck 는 시험 시작에서 pin 입력으로 들어가고,
            // 단독 점검에서는 홈으로 종료되도록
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
            TestDestination.ExamUrlInput -> destination = TestDestination.ExamQr
            TestDestination.ExamPinInput -> {
                examEntryLoginViewModel.clearError()
                destination = TestDestination.ExamUrlInput
            }
            // Mock E2E 진입은 entry chain 을 건너뛰므로 ExamPinInput 으로 돌아가면 안 됨 → Launcher 로.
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
                        // pin 입력은 시험 시작 플로우 시작으로 잡고 시험 입장 모드로 진입(ExamEntry)
                        onPinInputClick = {
                            precheckFlowMode = PrecheckFlowMode.ExamEntry
                            resetExamEntryFlow()
                            destination = TestDestination.ExamUrlInput
                        },
                        // 단독 점검은 단독 점검 모드로 진입(Standalone)
                        onDeviceCheckClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.DeviceCheck
                        },
                        onMonitoringClick = { destination = TestDestination.MonitoringGate },
                        onVlmTestClick = { destination = TestDestination.VlmTest },
                        onFaceBlurTestClick = { destination = TestDestination.FaceBlurTest },
                        onProctoringPipelineTestClick = { destination = TestDestination.ProctoringPipelineTest },
                        onObjectDetectionTestClick = { destination = TestDestination.ObjectDetectionTest },
                        // 신분증 테스트 화면은 단독 점검과 같아서 standalone 모드로 진입.
                        onIdentityTestClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            resetIdentityFlow()
                            destination = TestDestination.IdentityCapture
                        },
                        // entry 단계 건너뛰고 ExamMain → ExamEnd 만 빠르게 검증.
                        // proctoringDebugMode=true → 디버그 오버레이/카메라 전환 노출.
                        onMockFullFlowClick = {
                            isMockFullFlow = true
                            destination = TestDestination.ExamMain
                        }
                    )
                }

                TestDestination.Home -> {
                    HomeScreen(
                        modifier = Modifier.fillMaxSize(),
                        onExamStartClick = {
                            // 시험 시작하기는 서버 연동이 붙는 공식 입장 플로우의 시작점이다.
                            // 이후 사전점검 화면들은 이 mode를 보고 연쇄 이동 정책을 분기한다.
                            precheckFlowMode = PrecheckFlowMode.ExamEntry
                            resetExamEntryFlow()
                            destination = TestDestination.ExamQr
                        },
                        onDeviceCheckClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.DeviceCheck
                        },
                        // 신분증/얼굴 점검을 단독 실행시에는 시험 입장 플로우랑 분리한다.
                        onIdentityCardClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            resetIdentityFlow()
                            destination = TestDestination.IdentityCapture
                        },
                        // 홈의 주변 환경 촬영 카드 클릭 시 환경 점검 화면으로 이동한다.
                        onEnvironmentClick = {
                            precheckFlowMode = PrecheckFlowMode.Standalone
                            destination = TestDestination.EnvironmentCapture
                        },
                        // 카메라 세팅 단독 점검 실행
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

                        // 뒤로가기 버튼이 ExamEntry 는 PIN 입력. Stanclone은 Home으로 이동
                        onBack = {
                            destination = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                TestDestination.ExamPinInput
                            } else {
                                TestDestination.Home
                            }
                        },

                        // 시험 시작에서는 기기 점검 후 완료시 신분증 인증 페이지로
                        // 단독 점검시 홈으로 이동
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
                            // 개별 점검은 서버 판정 없이 ocr 결과 확인 후 기존 흐름대로 진행.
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

                        // 신분증 촬영에서 이탈하면 인증 상태 버리기
                        // 시험 입장시에는 입장 상태까지 초기화.
                        onBackClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        // 홈으로 나가면 인증 상태 버리기
                        // 시험 입장 중에는 qr, url 입력상태도 초기화
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },
                        onCaptureDone = {
                            val state = identityViewModel.uiState.value
                            verifiedName = state.ocrName.takeIf { it.isNotBlank() } ?: "목업 데이터"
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

                        // 시험 입장일때 홈으로 나가면 입장 플로우부터 시작하기 위해 초기화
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
                                    "이름을 인식하지 못했습니다. 다시 촬영해주세요."
                                )
                                return@OcrResultRoute
                            }

                            val session = examEntrySession
                            val deviceId = session?.deviceId
                            if (session?.accessToken.isNullOrBlank() || deviceId == null) {
                                identityPrecheckViewModel.showError(
                                    "본인 확인에 필요한 시험 정보가 없습니다. 다시 입장해주세요."
                                )
                                return@OcrResultRoute
                            }

                            // 실제 시험 입장에서는 ocr  이름을 서버로 보내고,
                            // 서버가 응시자 이름과 비교한 결과로만 다음 단계 이동 결정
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

                        // 얼굴 인식 중 홈으로 나가면 입장 플로우부터 시작하기 위해 초기화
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

                        // 시험 입장 과정에서 얼굴 인증 성공시 다음 단게, 실패시 재인증 버튼
                        // 단독 점검에서는 홈으로 이동
                        actionButtonText = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                            if (verifiedFaceMatched) "다음 단계로" else "다시 인증하기"
                        } else {
                            "홈으로"
                        },
                        onBackClick = { destination = TestDestination.FaceVerification },

                        // 신분증 - 얼굴 인증 성공 후 mode 에 따라 동작 다름
                        // 시험 입장시에는 환경 점검으로
                        // 단독 점검에서는 홈으로 이동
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

                        // 시험 입장 중 환경 점검 중단시 시험 입장 상태 초기화
                        // 단독 점검 종료시는 그냥 홈으로 이동.
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        // 환경 점검 완료
                        // 시험 입장 : PATCH environment 후 성공 시 카메라 세팅으로 이동
                        // 단독 검사 : 홈으로 즉시 이동 (API 호출 없음)
                        onCompletedHomeClick = {
                            val nextDest = if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                TestDestination.CameraSetting
                            } else {
                                TestDestination.Home
                            }

                            val session = examEntrySession

                            // Standalone 또는 세션 미보유 → API 스킵하고 즉시 라우팅.
                            if (
                                precheckFlowMode != PrecheckFlowMode.ExamEntry ||
                                session == null ||
                                session.accessToken.isBlank() ||
                                session.deviceId == null
                            ) {
                                destination = nextDest
                                return@EnvironmentCaptureRoute
                            }

                            // ExamEntry — 환경 점검 결과 저장 후 다음 단계 이동.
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

                        // 시험 입장 중 카메라 세팅에서 나가면 입장 관련 상태 초기화
                        // 단독 점검 종료시는 그냥 홈으로 이동
                        onHomeClick = {
                            resetIdentityFlow()
                            if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                resetExamEntryFlow()
                            }
                            destination = TestDestination.Home
                        },

                        //  시험 입장 : PATCH camera 후 성공 시 시험 입장 대기 화면으로 이동
                        //  단독 점검 : 홈으로 즉시 이동 (API 호출 없음)
                        onCompletedHomeClick = {
                            val goToNext: () -> Unit = {
                                if (precheckFlowMode == PrecheckFlowMode.ExamEntry) {
                                    scheduledStartMillis = System.currentTimeMillis() + 10_000L
                                    destination = TestDestination.ExamWaiting
                                } else {
                                    destination = TestDestination.Home
                                }
                            }

                            val session = examEntrySession

                            // Standalone 또는 세션 미보유 → API 스킵하고 즉시 라우팅.
                            if (
                                precheckFlowMode != PrecheckFlowMode.ExamEntry ||
                                session == null ||
                                session.accessToken.isBlank() ||
                                session.deviceId == null
                            ) {
                                goToNext()
                                return@CameraSettingRoute
                            }

                            // ExamEntry — 카메라 위치 점검 PATCH 성공 후, AI delegate PATCH 를 fire-and-forget 으로 전송.
                            // ObjectDetector.setup() 이 NPU→GPU→CPU fallback 한 실제 결과값을 그대로 전달.
                            // AI delegate 는 실패해도 사용자 흐름을 막지 않는다 (ViewModel 내부에서 로그만 남김).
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
                        onEnterExamClick = { destination = TestDestination.ExamMain },
                        onHomeClick = {
                            resetIdentityFlow()
                            resetExamEntryFlow()
                            destination = TestDestination.Home
                        }
                    )
                }

                TestDestination.ExamQr -> {
                    QrRegistrationScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { destination = TestDestination.Home },
                        onUrlDirectInputClick = { destination = TestDestination.ExamUrlInput },
                        onQrScanned = { accessUrl ->
                            examEntryLoginViewModel.clearError()
                            openExamEntryPinInput(accessUrl)
                        }
                    )
                }

                TestDestination.ExamUrlInput -> {
                    UrlDirectInputScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { destination = TestDestination.ExamQr },
                        onConnectClick = { accessUrl ->
                            examEntryLoginViewModel.clearError()
                            openExamEntryPinInput(accessUrl)
                        },
                        showMockEntryButton = isDebugBuild,
                        onMockEntryClick = { startMockExamEntry() },
                        onQrRegistrationClick = { destination = TestDestination.ExamQr }
                    )
                }

                TestDestination.ExamPinInput -> {
                    AnviPinInputScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = {
                            examEntryLoginViewModel.clearError()
                            destination = TestDestination.ExamUrlInput
                        },
                        errorMessage = examEntryLoginUiState.errorMessage,
                        isLoading = examEntryLoginUiState.isLoading,
                        showMockEntryButton = isDebugBuild,
                        onMockEntryClick = { startMockExamEntry() },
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
                        onEndExamClick = { destination = TestDestination.ExamEnd },
                        // Mock E2E 진입 시에만 디버그 오버레이 + 카메라 전환 노출
                        proctoringDebugMode = isMockFullFlow,
                    )
                }

                TestDestination.ExamEnd -> {
                    ExamEndScreen(
                        modifier = Modifier.fillMaxSize(),
                        onHomeClick = {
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
                Text("AI 모델(2.5GB) 다운로드가 필요합니다.")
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
            text = "실행할 화면을 선택하세요.",
            style = MaterialTheme.typography.bodyLarge,
        )
        Spacer(modifier = Modifier.height(AppSpacing.xxxl))

        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(AppSpacing.lg)) {
                // 전체 시험 진행(ExamMain → ExamEnd) E2E mock — 디버그 오버레이/카메라 전환 노출.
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

                // --- 신분증 인식 테스트 (OCR Only) ---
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
