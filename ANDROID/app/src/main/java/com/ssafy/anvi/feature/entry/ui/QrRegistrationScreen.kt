package com.ssafy.anvi.feature.entry.ui

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.barcode.common.Barcode
import com.google.mlkit.vision.common.InputImage
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppElevation
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSize
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppStroke
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.core.ui.BackCircleButton
import com.ssafy.anvi.feature.entry.util.AccessUrlParser
import java.util.concurrent.Executors
import kotlin.math.min

@Composable
fun QrRegistrationScreen(
    modifier: Modifier = Modifier,
    onBack: () -> Unit,
    onUrlDirectInputClick: () -> Unit = {},
    onQrScanned: (String) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    // DeviceCheckScreen 과 동일한 스케일 공식을 사용해 뒤로가기 버튼 크기/상단 여백을 통일한다.
    val configuration = LocalConfiguration.current
    val widthScale = configuration.screenWidthDp / 480f
    val heightScale = configuration.screenHeightDp / 1040f
    val layoutScale = min(widthScale, heightScale).coerceIn(0.84f, 1.18f)
    val screenVerticalPadding = (AppSpacing.lg * layoutScale).coerceAtLeast(AppSpacing.md)
    val topBarButtonSize = (AppSpacing.giant * layoutScale).coerceAtLeast(AppSpacing.xlPlus)

    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val previewView = remember {
        PreviewView(context).apply {
            implementationMode = PreviewView.ImplementationMode.COMPATIBLE
        }
    }

    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    var torchEnabled by remember { mutableStateOf(false) }
    var boundCamera by remember { mutableStateOf<Camera?>(null) }
    var scannerError by remember { mutableStateOf<String?>(null) }
    var isScanLocked by remember { mutableStateOf(false) }
    val cameraExecutor = remember { Executors.newSingleThreadExecutor() }
    val barcodeScanner = remember {
        BarcodeScanning.getClient()
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted -> hasCameraPermission = granted }
    )

    DisposableEffect(lifecycleOwner, hasCameraPermission, torchEnabled) {
        if (!hasCameraPermission) {
            onDispose { }
        } else {
            val cameraProviderFuture = ProcessCameraProvider.getInstance(context)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                    .also { useCase ->
                        useCase.setAnalyzer(cameraExecutor) { imageProxy ->
                            if (isScanLocked) {
                                imageProxy.close()
                            } else {
                                analyzeQrFrame(
                                    imageProxy = imageProxy,
                                    barcodeScanner = barcodeScanner,
                                    onParsed = { accessUrl ->
                                        isScanLocked = true
                                        scannerError = null
                                        onQrScanned(accessUrl)
                                    },
                                    onInvalid = {
                                        scannerError = it
                                    }
                                )
                            }
                        }
                    }

                cameraProvider.unbindAll()
                boundCamera = cameraProvider.bindToLifecycle(
                    lifecycleOwner,
                    CameraSelector.DEFAULT_BACK_CAMERA,
                    preview,
                    analysis
                )
                boundCamera?.cameraControl?.enableTorch(torchEnabled)
            }, ContextCompat.getMainExecutor(context))

            onDispose {
                runCatching {
                    ProcessCameraProvider.getInstance(context).get().unbindAll()
                }
                boundCamera = null
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            barcodeScanner.close()
            cameraExecutor.shutdown()
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(Color.White)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = AppSpacing.xlPlus, vertical = screenVerticalPadding)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // QR 등록 화면도 동일한 공용 뒤로가기 아이콘을 사용한다.
            BackCircleButton(
                onClick = onBack,
                size = topBarButtonSize,
            )

            Text(
                text = "QR 코드 등록",
                color = AppColors.textPrimary,
                style = AppTypographyTokens.screenTitle.scaled(layoutScale),
                modifier = Modifier.padding(
                    start = (AppSpacing.lg * layoutScale).coerceAtLeast(AppSpacing.md)
                )
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.xxxl))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(AppRadius.xxl),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = AppElevation.none)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(AppRadius.xlg))
                    .background(Color.Black)
            ) {
                if (hasCameraPermission) {
                    AndroidView(
                        factory = { previewView },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    permissionLauncher.launch(Manifest.permission.CAMERA)
                }

                QrGuideOverlay(modifier = Modifier.matchParentSize())

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(
                            start = AppSpacing.xl,
                            end = AppSpacing.xl,
                            bottom = AppSpacing.xl
                        )
                ) {
                    Text(
                        text = "사각형 프레임 안에 QR 코드를 맞춰주세요.",
                        color = Color.White,
                        style = AppTypographyTokens.bodyStrong
                    )
                    Text(
                        text = "시험에 필요한 정보를 카메라로 빠르게 불러옵니다.",
                        color = Color.White.copy(alpha = 0.78f),
                        style = AppTypographyTokens.heroBody,
                        modifier = Modifier.padding(top = AppSpacing.xs)
                    )
                    scannerError?.let { error ->
                        Text(
                            text = error,
                            color = Color(0xFFFFC5C5),
                            style = AppTypographyTokens.heroBody,
                            modifier = Modifier.padding(top = AppSpacing.xs)
                        )
                    }
                }
            }
        }

        Button(
            onClick = {
                val nextValue = !torchEnabled
                torchEnabled = nextValue
                boundCamera?.cameraControl?.enableTorch(nextValue)
            },
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AppSpacing.lg)
                .height(AppSize.buttonHeight),
            shape = RoundedCornerShape(AppRadius.mdLg),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = AppElevation.xl,
                pressedElevation = AppElevation.md
            ),
            colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary)
        ) {
            Text(
                text = if (torchEnabled) "플래시 끄기" else "플래시 켜기",
                color = AppColors.textInverse,
                style = AppTypographyTokens.bodyMedium.copy(fontWeight = FontWeight.Bold)
            )
        }

        OutlinedButton(
            onClick = onUrlDirectInputClick,
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = AppSpacing.md)
                .height(AppSize.buttonHeight),
            shape = RoundedCornerShape(AppRadius.mdLg),
            border = BorderStroke(AppStroke.thin, AppColors.controlBorder),
            elevation = ButtonDefaults.buttonElevation(
                defaultElevation = AppElevation.lg,
                pressedElevation = AppElevation.sm
            ),
            colors = ButtonDefaults.outlinedButtonColors(
                containerColor = Color.White,
                contentColor = AppColors.textPrimary
            )
        ) {
            Text(
                text = "URL 직접 입력",
                style = AppTypographyTokens.bodyMedium
            )
        }
    }
}

private fun analyzeQrFrame(
    imageProxy: ImageProxy,
    barcodeScanner: com.google.mlkit.vision.barcode.BarcodeScanner,
    onParsed: (String) -> Unit,
    onInvalid: (String) -> Unit
) {
    val mediaImage = imageProxy.image
    if (mediaImage == null) {
        imageProxy.close()
        return
    }

    val image = InputImage.fromMediaImage(mediaImage, imageProxy.imageInfo.rotationDegrees)
    barcodeScanner.process(image)
        .addOnSuccessListener { barcodes ->
            val raw = barcodes.firstNotNullOfOrNull { barcode ->
                if (barcode.format == Barcode.FORMAT_QR_CODE) barcode.rawValue else null
            }
            if (raw != null) {
                AccessUrlParser.parse(raw)
                    .onSuccess(onParsed)
                    .onFailure { onInvalid("시험 QR 코드 형식이 아닙니다.") }
            }
        }
        .addOnFailureListener {
            onInvalid("QR 인식 중 오류가 발생했습니다.")
        }
        .addOnCompleteListener {
            imageProxy.close()
        }
}

@Composable
private fun QrGuideOverlay(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val frameSize = size.width * AppSize.qrFrameRatio
        val left = (size.width - frameSize) / 2f
        val top = (size.height - frameSize) / 2f + AppSize.qrGuideOffset.toPx()
        val right = left + frameSize
        val bottom = top + frameSize

        val outer = Path().apply {
            addRect(Rect(0f, 0f, size.width, size.height))
        }
        val inner = Path().apply {
            addRect(Rect(left, top, right, bottom))
        }
        val mask = Path.combine(PathOperation.Difference, outer, inner).apply {
            fillType = PathFillType.EvenOdd
        }

        clipPath(mask) {
            drawRect(Color.Black.copy(alpha = 0.42f))
        }

        val guideColor = Color(0xFF2F80ED)
        val corner = AppSpacing.xxxxl.toPx()
        val stroke = AppStroke.bold.toPx()

        drawLine(guideColor, Offset(left, top), Offset(left + corner, top), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(left, top), Offset(left, top + corner), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(right, top), Offset(right - corner, top), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(right, top), Offset(right, top + corner), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(left, bottom), Offset(left + corner, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(left, bottom), Offset(left, bottom - corner), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(right, bottom), Offset(right - corner, bottom), strokeWidth = stroke, cap = StrokeCap.Round)
        drawLine(guideColor, Offset(right, bottom), Offset(right, bottom - corner), strokeWidth = stroke, cap = StrokeCap.Round)
        drawRect(
            color = guideColor,
            topLeft = Offset(left, top),
            size = Size(frameSize, frameSize),
            style = Stroke(width = AppStroke.regular.toPx())
        )
    }
}

// DeviceCheckScreen 과 동일 공식 — lineHeight가 NaN일 때만 fontSize 와 함께 스케일한다.
private fun TextStyle.scaled(scale: Float): TextStyle {
    val normalizedScale = scale.coerceIn(0.84f, 1.18f)
    val scaledFontSize = if (fontSize.value.isNaN()) fontSize else (fontSize.value * normalizedScale).sp
    val scaledLineHeight = if (lineHeight.value.isNaN()) lineHeight else (lineHeight.value * normalizedScale).sp
    return copy(fontSize = scaledFontSize, lineHeight = scaledLineHeight)
}

