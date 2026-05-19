package com.ssafy.anvi.feature.surroundings.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.feature.surroundings.model.EnvironmentPrecheckUiState
import kotlinx.coroutines.delay

/**
 * 환경 촬영 흐름의 두 단계.
 * - CAPTURING: 사용자가 360° 회전하며 12장 스냅샷 캡처
 * - RESULT: 자동 분석 결과 + 부정 검출 시 재촬영 강제
 */
private enum class EnvironmentPhase { CAPTURING, RESULT }

/**
 * 환경 촬영 흐름의 단일 진입점. 같은 ViewModel을 공유하면서 phase 상태로
 * 캡처 화면과 결과 화면을 자동 전환한다.
 *
 * **자동 전환 규칙**
 * - uiState.isComplete가 true가 되면 → RESULT 페이즈
 * - 재촬영 요청 시 reset() + CAPTURING 페이즈
 *
 * **재진입 시 초기화**: LaunchedEffect(Unit)에서 매번 reset() 호출.
 * 이전 세션의 스냅샷·분석 결과를 모두 비우고 신규 시작.
 *
 * **MainActivity와의 계약**
 * - onHomeClick: 사용자가 명시적으로 홈으로 돌아가고 싶을 때 (미완료 상태 가능)
 * - onCompletedHomeClick: 환경 점검 통과 후 다음 단계로 — isEnvironmentCheckCompleted=true 처리
 */
@Composable
fun EnvironmentCaptureRoute(
    onHomeClick: () -> Unit = {},
    onCompletedHomeClick: () -> Unit = {},
    nextButtonLabel: String = "다음 단계로",
    precheckUiState: EnvironmentPrecheckUiState = EnvironmentPrecheckUiState(),
    onPrecheckErrorDismiss: () -> Unit = {},
    viewModel: EnvironmentScanViewModel = viewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val resultState by viewModel.resultState.collectAsState()

    var phase by remember { mutableStateOf(EnvironmentPhase.CAPTURING) }

    LaunchedEffect(Unit) {
        viewModel.reset()
        phase = EnvironmentPhase.CAPTURING
    }

    LaunchedEffect(uiState.isComplete) {
        if (uiState.isComplete) {
            delay(1200)
            phase = EnvironmentPhase.RESULT
        }
    }

    when (phase) {
        EnvironmentPhase.CAPTURING -> {
            EnvironmentCaptureScreen(
                uiState = uiState,
                onHomeClick = onHomeClick,
                onCompletedHomeClick = onCompletedHomeClick,
                onFrame = viewModel::onFrame,
                onStart = viewModel::start,
                onStop = viewModel::stopTracking,
                onReset = viewModel::reset,
            )
        }
        EnvironmentPhase.RESULT -> {
            EnvironmentResultScreen(
                state = resultState,
                nextButtonLabel = nextButtonLabel,
                precheckUiState = precheckUiState,
                onRetake = {
                    onPrecheckErrorDismiss()
                    viewModel.reset()
                    phase = EnvironmentPhase.CAPTURING
                },
                onNext = {
                    onCompletedHomeClick()
                },
                onHomeClick = onHomeClick,
                onPrecheckErrorDismiss = onPrecheckErrorDismiss,
            )
        }
    }
}
