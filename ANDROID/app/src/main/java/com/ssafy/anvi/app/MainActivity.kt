package com.ssafy.anvi.app

import android.Manifest
import android.content.pm.PackageManager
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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import com.ssafy.anvi.feature.surroundings.ui.EnvironmentCaptureRoute
import com.ssafy.anvi.feature.devicecheck.ui.DeviceCheckScreen
import com.ssafy.anvi.feature.home.ui.HomeScreen
import com.ssafy.anvi.feature.identity.ui.face.FaceVerificationRoute
import com.ssafy.anvi.feature.identity.ui.face.FaceVerificationSuccessScreen
import com.ssafy.anvi.feature.identity.ui.ocr.OcrResultRoute
import com.ssafy.anvi.feature.identity.ui.IdentityVerificationRoute
import com.ssafy.anvi.feature.identity.model.IdentityTestMode
import com.ssafy.anvi.feature.identity.viewmodel.IdentityVerificationViewModel
import com.ssafy.anvi.feature.monitoring.ui.ExamEndScreen
import com.ssafy.anvi.feature.monitoring.ui.ExamMainScreen
import com.ssafy.anvi.feature.monitoring.ui.MonitoringScreen
import com.ssafy.anvi.feature.entry.ui.AnviPinInputScreen
import com.ssafy.anvi.feature.entry.ui.QrRegistrationScreen
import com.ssafy.anvi.feature.entry.ui.UrlDirectInputScreen
import com.ssafy.anvi.feature.monitoring.vlm_test.VlmTestScreen
import com.ssafy.anvi.feature.privacy.ui.FaceBlurTestScreen
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ANVITheme {
                MainEntryPoint()
            }
        }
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
    Monitoring,
    VlmTest,
    FaceBlurTest,
}

@Composable
private fun MainEntryPoint() {
    val context = LocalContext.current
    var destination by rememberSaveable { mutableStateOf(TestDestination.Launcher) }
    var identityResetSignal by rememberSaveable { mutableStateOf(0) }
    var verifiedName by rememberSaveable { mutableStateOf("Hong Gil Dong") }
    var verifiedBirthDate by rememberSaveable { mutableStateOf("990101") }
    var verifiedFaceMatched by rememberSaveable { mutableStateOf(false) }
    var hasRequestedStartupCameraPermission by rememberSaveable { mutableStateOf(false) }
    var isDeviceCheckCompleted by rememberSaveable { mutableStateOf(false) }
    var isIdentityCheckCompleted by rememberSaveable { mutableStateOf(false) }
    var isEnvironmentCheckCompleted by rememberSaveable { mutableStateOf(false) }
    var isCameraSettingCompleted by rememberSaveable { mutableStateOf(false) }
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

    BackHandler(enabled = destination != TestDestination.Launcher) {
        when (destination) {
            TestDestination.Home -> destination = TestDestination.Launcher
            TestDestination.DeviceCheck -> destination = TestDestination.Home
            TestDestination.IdentityCapture -> {
                resetIdentityFlow()
                destination = TestDestination.Home
            }
            TestDestination.OcrResult -> destination = TestDestination.IdentityCapture
            TestDestination.FaceVerification -> destination = TestDestination.OcrResult
            TestDestination.FaceVerificationSuccess -> destination = TestDestination.FaceVerification
            TestDestination.EnvironmentCapture -> destination = TestDestination.Home
            TestDestination.CameraSetting -> destination = TestDestination.Home
            TestDestination.ExamQr -> destination = TestDestination.Home
            TestDestination.ExamUrlInput -> destination = TestDestination.ExamQr
            TestDestination.ExamPinInput -> destination = TestDestination.ExamUrlInput
            TestDestination.ExamMain -> destination = TestDestination.ExamPinInput
            TestDestination.ExamEnd -> destination = TestDestination.Home
            TestDestination.MonitoringGate -> destination = TestDestination.Launcher
            TestDestination.Monitoring -> destination = TestDestination.Launcher
            TestDestination.VlmTest -> destination = TestDestination.Launcher
            TestDestination.FaceBlurTest -> destination = TestDestination.Launcher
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
                        onPinInputClick = { destination = TestDestination.ExamPinInput },
                        onDeviceCheckClick = { destination = TestDestination.DeviceCheck },
                        onMonitoringClick = { destination = TestDestination.MonitoringGate },
                        onVlmTestClick = { destination = TestDestination.VlmTest },
                        onFaceBlurTestClick = { destination = TestDestination.FaceBlurTest },
                        onIdentityTestClick = { mode ->
                            identityViewModel.setTestMode(mode)
                            resetIdentityFlow()
                            destination = TestDestination.IdentityCapture
                        }
                    )
                }

                TestDestination.Home -> ScreenContainer(
                    title = "HomeScreen",
                    onBack = { destination = TestDestination.Launcher },
                ) {
                    HomeScreen(
                        modifier = Modifier.fillMaxSize(),
                        isDeviceCheckCompleted = isDeviceCheckCompleted,
                        isIdentityCheckCompleted = isIdentityCheckCompleted,
                        isEnvironmentCheckCompleted = isEnvironmentCheckCompleted,
                        isCameraSettingCompleted = isCameraSettingCompleted,
                        onExamStartClick = { destination = TestDestination.ExamQr },
                        onDeviceCheckClick = { destination = TestDestination.DeviceCheck },
                        onIdentityCardClick = {
                            resetIdentityFlow()
                            destination = TestDestination.IdentityCapture
                        },
                        // 홈의 주변 환경 촬영 카드 클릭 시 환경 점검 화면으로 이동한다.
                        onEnvironmentClick = { destination = TestDestination.EnvironmentCapture },
                        onCameraSettingClick = { destination = TestDestination.CameraSetting }
                    )
                }

                TestDestination.DeviceCheck -> {
                    DeviceCheckScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { destination = TestDestination.Home },
                        onCompleteClick = {
                            isDeviceCheckCompleted = true
                            destination = TestDestination.Home
                        }
                    )
                }

                TestDestination.IdentityCapture -> {
                    val identityViewModel: IdentityVerificationViewModel = viewModel()
                    IdentityVerificationRoute(
                        onBackClick = {
                            resetIdentityFlow()
                            destination = TestDestination.Home
                        },
                        onHomeClick = {
                            resetIdentityFlow()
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
                    val state = identityViewModel.uiState.value
                    OcrResultRoute(
                        ocrName = state.ocrName.ifBlank { verifiedName },
                        ocrBirth = state.ocrResidentIdMasked.ifBlank { verifiedBirthDate },
                        latencyMs = state.latencyMs,
                        onBackClick = { destination = TestDestination.IdentityCapture },
                        onHomeClick = { destination = TestDestination.Launcher },
                        onRetakeClick = {
                            identityViewModel.resetOcr()
                            destination = TestDestination.IdentityCapture
                        },
                        onNextClick = { destination = TestDestination.FaceVerification },
                    )
                }

                TestDestination.FaceVerification -> {
                    FaceVerificationRoute(
                        onBackClick = { destination = TestDestination.OcrResult },
                        onHomeClick = {
                            resetIdentityFlow()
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
                        onBackClick = { destination = TestDestination.FaceVerification },
                        onHomeClick = {
                            // 얼굴 인증 성공 화면에서 홈으로 복귀하면 신원 확인 단계를 완료 처리한다.
                            isIdentityCheckCompleted = true
                            resetIdentityFlow()
                            destination = TestDestination.Home
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                TestDestination.EnvironmentCapture -> {
                    EnvironmentCaptureRoute(
                        // 환경 점검 화면의 홈 버튼으로 메인 홈 화면에 복귀한다.
                        onHomeClick = { destination = TestDestination.Home },
                        onCompletedHomeClick = {
                            isEnvironmentCheckCompleted = true
                            destination = TestDestination.Home
                        }
                    )
                }

                TestDestination.CameraSetting -> {
                    CameraSettingRoute(
                        onHomeClick = { destination = TestDestination.Home },
                        onCompletedHomeClick = {
                            isCameraSettingCompleted = true
                            destination = TestDestination.Home
                        }
                    )
                }

                TestDestination.ExamQr -> {
                    QrRegistrationScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { destination = TestDestination.Home },
                        onUrlDirectInputClick = { destination = TestDestination.ExamUrlInput }
                    )
                }

                TestDestination.ExamUrlInput -> {
                    UrlDirectInputScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { destination = TestDestination.ExamQr },
                        onConnectClick = { destination = TestDestination.ExamPinInput },
                        onQrRegistrationClick = { destination = TestDestination.ExamQr }
                    )
                }

                TestDestination.ExamPinInput -> {
                    AnviPinInputScreen(
                        modifier = Modifier.fillMaxSize(),
                        onBack = { destination = TestDestination.ExamUrlInput },
                        onEnterExamClick = { destination = TestDestination.ExamMain }
                    )
                }

                TestDestination.ExamMain -> {
                    ExamMainScreen(
                        modifier = Modifier.fillMaxSize(),
                        onEndExamClick = { destination = TestDestination.ExamEnd }
                    )
                }

                TestDestination.ExamEnd -> {
                    ExamEndScreen(
                        modifier = Modifier.fillMaxSize(),
                        onHomeClick = { destination = TestDestination.Home }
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
    onIdentityTestClick: (IdentityTestMode) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(AppSpacing.xxxl)
            .statusBarsPadding(),
        verticalArrangement = Arrangement.Center,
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

                // --- 신분증 인식 테스트 모드 버튼들 ---
                Button(
                    onClick = { onIdentityTestClick(IdentityTestMode.OCR_ONLY) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("OCR Only 테스트 (Regex)")
                }
                Spacer(modifier = Modifier.height(AppSpacing.sm))
                Button(
                    onClick = { onIdentityTestClick(IdentityTestMode.OCR_VLM_MIX) },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("OCR + VLM 테스트 (Mixed)")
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
