package com.ssafy.anvi.feature.camerasetting.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.pm.ActivityInfo
import android.media.MediaPlayer
import androidx.camera.core.CameraSelector
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.BuildConfig
import com.ssafy.anvi.R
import com.ssafy.anvi.core.designsystem.theme.AppColors
import com.ssafy.anvi.core.designsystem.theme.AppRadius
import com.ssafy.anvi.core.designsystem.theme.AppSpacing
import com.ssafy.anvi.core.designsystem.theme.AppTypographyTokens
import com.ssafy.anvi.feature.camerasetting.ui.component.PostureAssessmentPanel
import com.ssafy.anvi.feature.camerasetting.ui.component.PostureDetectionMarker
import com.ssafy.anvi.feature.identity.ui.component.IdentityCameraPreview
import com.ssafy.anvi.feature.identity.ui.component.IdentityFlowTopBar

/**
 * 화면이 진행되는 단계.
 *  - Ready: 안내 + "시작하기" 버튼 (VM 추론 미가동)
 *  - Detecting: AI 분석 가동 — PostureAssessmentPanel 노출 + 자세교정 완료 시 다음 단계 이동
 */
private enum class CameraSettingPhase {
    Ready,
    Detecting,
}

/**
 * 응시자가 카메라 세팅을 하는 화면.
 *
 * **방향**: 가로(LANDSCAPE) 강제 잠금 + 시스템 바 immersive 숨김 — EnvironmentCaptureScreen 과 동일 패턴.
 *
 * **두 단계 표시**
 * - Ready: ReadyOverlay (안내 + 시작 버튼). 사용자가 거치 자세를 잡을 시간 확보.
 * - Detecting: 카메라 프리뷰 + 평가 패널 (펄스 → 초록 체크 → 자세교정 완료 배너).
 */
@Composable
fun CameraSettingScreen(
    onHomeClick: () -> Unit,
    onCompletedHomeClick: () -> Unit,
    viewModel: CameraSettingViewModel = viewModel(),
) {
    LockLandscape()
    HideSystemBars()

    var phase by remember { mutableStateOf(CameraSettingPhase.Ready) }
    val uiState by viewModel.uiState.collectAsState()
    // 응시자가 자기 모습을 거울처럼 보면서 자세를 잡도록 전면 카메라 사용.
    val lensFacing = CameraSelector.LENS_FACING_FRONT
    val isFrontCamera = lensFacing == CameraSelector.LENS_FACING_FRONT

    // 화면 떠날 때 VM 카운터/잠금 상태 초기화 — 재진입 시 다시 검증해야 함.
    DisposableEffect(Unit) {
        onDispose { viewModel.reset() }
    }

    // 자세 교정 완료 (isReady = false → true) 순간 한 번만 효과음 재생.
    // isReady 는 sticky 이므로 LaunchedEffect 가 두 번 호출될 일은 없다.
    val context = LocalContext.current
    LaunchedEffect(uiState.isReady) {
        if (uiState.isReady) {
            val player = MediaPlayer.create(context, R.raw.posture_complete)
            player?.apply {
                setOnCompletionListener { it.release() }
                start()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppColors.surface),
    ) {
        IdentityCameraPreview(
            modifier = Modifier.fillMaxSize(),
            lensFacing = lensFacing,
            onFrame = { bitmap, rotation, _ ->
                viewModel.onFrame(bitmap, rotation)
            },
        )

        IdentityFlowTopBar(
            onBackClick = null,
            onHomeClick = onHomeClick,
            rotateButtons = false,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(start = AppSpacing.lg, top = AppSpacing.lg),
        )

        if (phase == CameraSettingPhase.Detecting) {
            // AF 브래킷 스타일 검출 표시 — 카메라 위에 자연스럽게 떠 있음.
            // 전면 카메라는 PreviewView 가 자동 미러링하므로 마커 좌표도 미러링해서 시각 일치.
            PostureDetectionMarker(
                examineeBbox = uiState.examineeBbox,
                laptopBbox = uiState.laptopBbox,
                examineePassed = uiState.isExamineeUpperOk,
                laptopPassed = uiState.isLaptopOk,
                mirrorHorizontally = isFrontCamera,
                modifier = Modifier.fillMaxSize(),
            )

            PostureAssessmentPanel(
                state = uiState,
                onNextClick = onCompletedHomeClick,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = AppSpacing.xxxl),
            )

            // Detecting 단계에서도 강제 통과 — 노트북 탐지가 환경에 따라 안 되는 경우
            // (운영자/테스트가 시험 입장 자체를 검증해야 할 때) 막힘 방지용.
            Button(
                onClick = onCompletedHomeClick,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(AppSpacing.lg),
                colors = ButtonDefaults.buttonColors(containerColor = AppColors.errorText),
            ) {
                Text(
                    text = "테스트로 다음 단계",
                    color = AppColors.textInverse,
                    style = AppTypographyTokens.bodyStrong,
                )
            }
        } else {
            ReadyOverlay(
                onStart = {
                    phase = CameraSettingPhase.Detecting
                    viewModel.start()
                },
                onTestPass = onCompletedHomeClick,
            )
        }
    }
}

@Composable
private fun ReadyOverlay(
    onStart: () -> Unit,
    onTestPass: () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x66000000)),
    ) {
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = AppSpacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // 위쪽: [이미지 | 텍스트] 좌우 배치 — 두 영역 높이 동일하게.
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                // 왼쪽: 거치 자세 예시 이미지
                Image(
                    painter = painterResource(R.drawable.posture_guide),
                    contentDescription = "카메라 거치 예시",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .width(280.dp)
                        .height(200.dp),
                )

                // 오른쪽: 가이드 텍스트 (이미지와 동일 높이로 정렬). 좌상단 홈 버튼 가리지 않도록 가로 폭 제한.
                Box(
                    modifier = Modifier
                        .height(200.dp)
                        .widthIn(max = 360.dp)
                        .background(Color(0xCC1D1F24), RoundedCornerShape(AppRadius.smMd))
                        .padding(horizontal = AppSpacing.xl, vertical = AppSpacing.lg),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Text(
                        text = "1. 응시자 측면을 거치해 주세요.\n" +
                            "2. 카메라 각도를 30~45도로 맞춰 주세요.\n" +
                            "3. 응시자와 노트북이 모두 프레임에 보이도록 해주세요.",
                        color = AppColors.textInverse,
                        style = AppTypographyTokens.bodyMedium,
                        textAlign = TextAlign.Start,
                    )
                }
            }

            // 아래쪽: [시작하기] [테스트로 다음 단계] 가로 나란히 배치
            Row(
                modifier = Modifier.padding(top = AppSpacing.xl),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onStart,
                    colors = ButtonDefaults.buttonColors(containerColor = AppColors.primary),
                ) {
                    Text(text = "시작하기", style = AppTypographyTokens.bodyStrong)
                }

                // 자세 교정 우회용 디버그 버튼 — debug 빌드에서만 노출.
                // release APK 에는 보이지 않아 응시자가 검증을 우회할 수 없다.
                if (BuildConfig.DEBUG) {
                    Button(
                        onClick = onTestPass,
                        colors = ButtonDefaults.buttonColors(containerColor = AppColors.errorText),
                    ) {
                        Text(
                            text = "테스트로 다음 단계",
                            color = AppColors.textInverse,
                            style = AppTypographyTokens.bodyStrong,
                        )
                    }
                }
            }
        }
    }
}

/**
 * 화면 진입 동안 Activity orientation 을 LANDSCAPE 로 잠그고 이탈 시 원복.
 *
 * AndroidManifest 의 configChanges 선언과 함께 동작 — orientation 변경 시
 * Activity 가 재생성되지 않고 Compose 가 자동 reflow.
 */
@Composable
private fun LockLandscape() {
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val activity = context.findActivity() ?: return@DisposableEffect onDispose { }
        val original = activity.requestedOrientation
        activity.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        onDispose {
            activity.requestedOrientation = original
        }
    }
}

/**
 * 화면 진입 동안 status bar + navigation bar 모두 immersive 모드로 숨김.
 */
@Composable
private fun HideSystemBars() {
    val view = LocalView.current
    val context = LocalContext.current
    DisposableEffect(Unit) {
        val window = context.findActivity()?.window
            ?: return@DisposableEffect onDispose { }
        val controller = WindowCompat.getInsetsController(window, view)
        val previousBehavior = controller.systemBarsBehavior
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller.show(WindowInsetsCompat.Type.systemBars())
            controller.systemBarsBehavior = previousBehavior
        }
    }
}

private fun Context.findActivity(): Activity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}
