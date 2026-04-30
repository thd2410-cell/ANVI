package com.ssafy.anvi.feature.environment.presentation

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ssafy.anvi.feature.environment.sensor.RotationTracker
import com.ssafy.anvi.feature.environment.sensor.RotationTracker.Companion.MAX_SNAPSHOTS
import com.ssafy.anvi.feature.environment.sensor.RotationTracker.Companion.SNAPSHOT_INTERVAL_DEG
import com.ssafy.anvi.feature.monitoring.data.ObjectDetector
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.floor

private const val TAG = "EnvScan"
private const val JPEG_QUALITY = 80

/**
 * 360° 환경 촬영 화면의 ViewModel.
 *
 * **책임 범위**
 * 1. RotationTracker 구독으로 회전 진행도 [uiState] 노출
 * 2. 30°마다 카메라 frame을 JPG 압축해 in-memory 보관
 * 3. 360° 완료 시점에 자동으로 12장 분석(YOLO 추론)을 트리거
 * 4. 분석 결과를 [resultState]로 노출하여 결과 화면이 그대로 사용
 *
 * **두 가지 StateFlow 분리 이유**
 * - uiState: 캡처 화면 진행도 등 빈번하게 변하는 값
 * - resultState: 분석 결과 (캡처 후 1회만 set, 결과 화면 진입 후엔 변화 없음)
 *
 * **수명주기**: lazy로 생성된 ObjectDetector 는 onCleared에서 close() 호출.
 * snapshot 리스트는 reset(), releaseSnapshots(), onCleared 모두에서 비움.
 */
class EnvironmentScanViewModel(
    application: Application,
) : AndroidViewModel(application) {

    private val rotationTracker = RotationTracker(application.applicationContext)

    private val _uiState = MutableStateFlow(
        EnvironmentScanUiState(sensorAvailable = rotationTracker.isSensorAvailable())
    )
    val uiState: StateFlow<EnvironmentScanUiState> = _uiState.asStateFlow()

    private val _resultState = MutableStateFlow(EnvironmentResultUiState())
    val resultState: StateFlow<EnvironmentResultUiState> = _resultState.asStateFlow()

    private val _snapshots = mutableListOf<EnvironmentSnapshot>()
    val snapshots: List<EnvironmentSnapshot> get() = _snapshots.toList()

    @Volatile
    private var lastFrame: Bitmap? = null

    @Volatile
    private var nextSnapshotThreshold: Float = SNAPSHOT_INTERVAL_DEG

    private var trackerJob: Job? = null
    private var analysisJob: Job? = null

    private val detector by lazy {
        ObjectDetector(
            context = getApplication<Application>().applicationContext,
            classNames = ObjectDetector.ANVI_CLASSES,
        )
    }

    /**
     * 사용자가 START 버튼을 누른 시점 호출. 센서 추적과 스냅샷 수집이 시작된다.
     * orientation 변경(가로 잠금)에 의한 false-positive 회전 카운트를 방지하기 위해
     * 화면 진입 시 자동 시작이 아닌 명시적 START가 필요하다.
     */
    fun start() {
        if (_uiState.value.isStarted) return
        _snapshots.clear()
        nextSnapshotThreshold = SNAPSHOT_INTERVAL_DEG
        _uiState.value = EnvironmentScanUiState(
            isStarted = true,
            sensorAvailable = rotationTracker.isSensorAvailable(),
        )
        _resultState.value = EnvironmentResultUiState()
        startTrackerJob()
    }

    fun stopTracking() {
        trackerJob?.cancel()
        trackerJob = null
    }

    fun onFrame(bitmap: Bitmap, rotation: Int, timestamp: Long) {
        lastFrame = bitmap
    }

    /**
     * 화면 진입 시 호출 — 이전 세션 흔적 완전 제거.
     * 사용자가 START 버튼을 눌러야 실제 추적 시작.
     */
    fun reset() {
        stopTracking()
        analysisJob?.cancel()
        analysisJob = null
        _snapshots.clear()
        nextSnapshotThreshold = SNAPSHOT_INTERVAL_DEG
        lastFrame = null
        _uiState.value = EnvironmentScanUiState(
            sensorAvailable = rotationTracker.isSensorAvailable(),
        )
        _resultState.value = EnvironmentResultUiState()
    }

    fun releaseSnapshots() {
        _snapshots.clear()
        _uiState.update { it.copy(capturedSnapshots = 0, snapshots = emptyList()) }
    }

    /**
     * RotationTracker의 Flow를 viewModelScope 에서 구독.
     * isComplete가 false → true 로 천이하는 단 한 순간에 트래커를 멈추고 분석을 시작한다.
     * (매 emit마다 analyzeSnapshots 호출되지 않도록 wasComplete 가드 필수)
     */
    private fun startTrackerJob() {
        if (trackerJob?.isActive == true) return
        trackerJob = viewModelScope.launch {
            rotationTracker.stream().collect { state ->
                maybeCaptureSnapshot(state.accumulatedDegrees)
                val wasComplete = _uiState.value.isComplete
                _uiState.update {
                    it.copy(
                        progress = (state.accumulatedDegrees / 360f).coerceIn(0f, 1f),
                        degrees = state.accumulatedDegrees.toInt(),
                        direction = state.direction,
                        tooFast = state.tooFast,
                        reverseWarning = state.reverseWarning,
                        unstable = state.unstable,
                        tooQuickWarning = state.tooQuickWarning,
                        capturedSnapshots = _snapshots.size,
                        snapshots = _snapshots.toList(),
                        isComplete = state.isComplete,
                        sensorAvailable = state.sensorAvailable,
                        // 직전이 30°↑ 이고 갑자기 5° 미만으로 떨어지면 RotationTracker가 리셋한 것
                        justReset = it.degrees > 30 && state.accumulatedDegrees < 5f,
                    )
                }
                if (state.isComplete && !wasComplete) {
                    stopTracking()
                    analyzeSnapshots()
                }
            }
        }
    }

    /**
     * 12장 스냅샷을 순차적으로 YOLO 추론하여 [resultState]에 결과를 채운다.
     *
     * - Dispatchers.Default 에서 실행 (UI 스레드 차단 방지)
     * - 메모리 절약을 위해 한 장씩 디코드 → 추론 → recycle (동시 RAM 1장만 점유)
     * - 분석 완료 후 ANVI_CHEATING_CLASS_IDS로 위반 객체만 별도 필터링
     * - 중복 호출 가드: 이미 진행 중이면 무시
     */
    private fun analyzeSnapshots() {
        if (analysisJob?.isActive == true) return
        val snapshotsCopy = _snapshots.toList()
        if (snapshotsCopy.isEmpty()) return

        analysisJob = viewModelScope.launch {
            _resultState.update { it.copy(isAnalyzing = true, analyses = emptyList()) }
            val analyses = withContext(Dispatchers.Default) {
                snapshotsCopy.map { snap ->
                    val bitmap = BitmapFactory.decodeByteArray(
                        snap.jpegBytes, 0, snap.jpegBytes.size
                    )
                    val detections = if (bitmap != null) {
                        try {
                            detector.detectBlocking(bitmap, rotationDegrees = 0)
                        } finally {
                            bitmap.recycle()
                        }
                    } else emptyList()
                    val cheating = detections.filter {
                        it.classId in ObjectDetector.ANVI_CHEATING_CLASS_IDS
                    }
                    Log.d(TAG, "snap ${snap.degree}° → ${detections.size} det, ${cheating.size} 부정")
                    SnapshotAnalysis(
                        snapshot = snap,
                        detections = detections,
                        cheatingDetections = cheating,
                    )
                }
            }
            _resultState.update { it.copy(isAnalyzing = false, analyses = analyses) }
            Log.d(TAG, "분석 완료 → ${analyses.size}장 set")
        }
    }

    private fun maybeCaptureSnapshot(currentDegrees: Float) {
        if (_snapshots.size >= MAX_SNAPSHOTS) return
        if (currentDegrees < nextSnapshotThreshold) return
        val frame = lastFrame ?: return

        val degree = floor(currentDegrees / SNAPSHOT_INTERVAL_DEG).toInt() * SNAPSHOT_INTERVAL_DEG.toInt()
        val bytes = compressToJpeg(frame)
        _snapshots.add(
            EnvironmentSnapshot(
                jpegBytes = bytes,
                degree = degree,
                timestamp = System.currentTimeMillis(),
            )
        )
        nextSnapshotThreshold += SNAPSHOT_INTERVAL_DEG

        val totalKb = _snapshots.sumOf { it.jpegBytes.size } / 1024
        Log.d(TAG, "snapshot ${_snapshots.size}/$MAX_SNAPSHOTS at ${degree}°, total ${totalKb}KB")
    }

    private fun compressToJpeg(bitmap: Bitmap): ByteArray {
        val out = ByteArrayOutputStream()
        bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, out)
        return out.toByteArray()
    }

    override fun onCleared() {
        super.onCleared()
        stopTracking()
        analysisJob?.cancel()
        _snapshots.clear()
        lastFrame = null
        runCatching { detector.close() }
    }
}
