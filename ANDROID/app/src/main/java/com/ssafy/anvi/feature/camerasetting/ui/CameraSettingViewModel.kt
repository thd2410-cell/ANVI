package com.ssafy.anvi.feature.camerasetting.ui

import android.app.Application
import android.graphics.Bitmap
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.core.ai.posture.PostureGuide
import com.ssafy.anvi.core.ai.posture.PostureValidator
import com.ssafy.anvi.core.ai.posture.StabilityCounter
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.concurrent.atomic.AtomicBoolean

/**
 * 사전점검 카메라 세팅 화면의 ViewModel.
 *
 * **책임 범위**
 * 1. CameraX 가 흘려주는 매 프레임을 받아 YOLO(ObjectDetector) 추론 → PostureValidator 평가
 * 2. 평가 결과를 [StabilityCounter] 로 누적해 3 초 안정성 검사
 * 3. 결과를 [uiState] 로 노출 (게이트 PASS/FAIL / 진행도 / 다음 버튼 활성화 여부)
 *
 * **백프레셔**: detectBlocking 은 100ms+ 걸릴 수 있어 CameraX 의 KEEP_ONLY_LATEST 만으론 부족.
 * [isProcessing] AtomicBoolean 으로 추론 중 새 프레임을 추가로 드롭한다.
 */
class CameraSettingViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val detector by lazy {
        ObjectDetector(
            context = getApplication<Application>().applicationContext,
            classNames = ObjectDetector.ANVI_CLASSES,
        )
    }
    private val validator = PostureValidator()
    private val stabilityCounter = StabilityCounter(clock = { SystemClock.elapsedRealtime() })

    private val _uiState = MutableStateFlow(CameraSettingUiState())
    val uiState: StateFlow<CameraSettingUiState> = _uiState.asStateFlow()

    private val isProcessing = AtomicBoolean(false)

    @Volatile
    private var started: Boolean = false

    /** 사용자가 "AI 자세 교정 시작" 을 눌러 추론 단계로 진입할 때 호출. */
    fun start() {
        started = true
    }

    /**
     * CameraX ImageAnalysis 콜백에서 호출. 추론은 Dispatchers.Default 에서 비동기 실행.
     * [start] 호출 전이거나 이미 추론 중이면 즉시 반환해 프레임을 드롭한다.
     *
     * **회전 처리**: ANVI YOLO 모델은 가로 시점 (extract_frames.py 로 추출한 가로 영상 프레임) 으로
     * 학습되어 있어 imageInfo 의 rotationDegrees 를 무시하고 센서 원본 가로 비트맵을 그대로 모델에 넣는다.
     * EnvironmentScanViewModel 도 동일한 패턴으로 rotationDegrees = 0 을 전달.
     */
    fun onFrame(bitmap: Bitmap, rotationDegrees: Int) {
        if (!started) return
        if (!isProcessing.compareAndSet(false, true)) return
        viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.Default) {
                    val detections = detector.detectBlocking(bitmap, rotationDegrees = 0)
                    validator.validate(detections)
                }
                applyValidation(result)
            } finally {
                isProcessing.set(false)
            }
        }
    }

    /** 화면 진입 시 호출 — 이전 세션의 카운터/잠금 상태 모두 초기화. */
    fun reset() {
        started = false
        stabilityCounter.reset()
        _uiState.value = CameraSettingUiState()
    }

    private fun applyValidation(result: PostureValidator.Result) {
        val snapshot = stabilityCounter.update(allPassed = result.allPassed)
        val guide = PostureGuide.pick(result)
        _uiState.update {
            it.copy(
                passedGates = result.passedGates,
                failureReasons = result.failureReasons,
                examineeBbox = result.examineeBbox,
                laptopBbox = result.laptopBbox,
                stabilityProgress = snapshot.progress,
                stabilitySeconds = snapshot.progress * STABILITY_HOLD_SEC,
                isReady = snapshot.unlocked,
                guideMessage = guide,
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        runCatching { detector.close() }
    }

    companion object {
        const val STABILITY_HOLD_SEC: Float = 3f
    }
}
