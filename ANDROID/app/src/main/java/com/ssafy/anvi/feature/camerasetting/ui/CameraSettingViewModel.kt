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

    fun start() {
        started = true
    }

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
