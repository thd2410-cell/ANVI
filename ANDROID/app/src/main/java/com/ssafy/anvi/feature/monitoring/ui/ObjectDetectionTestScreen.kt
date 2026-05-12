package com.ssafy.anvi.feature.monitoring.ui

import android.Manifest
import android.app.Activity
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

/**
 * ObjectDetector(YOLO TFLite) 만 단독 검증하는 화면.
 *
 * MonitoringScreen 은 진입 시 ~2.5GB Gemma VLM 다운로드/로딩 게이트가 강제되어
 * 객체 탐지만 빠르게 검증하기 어렵다. 이 화면은 VLM/FaceBlur/Pipeline 일체 의존 없이
 * [CameraPreview] 의 onCheatingDetected = null 로 카메라 + YOLO 박스 시각화만 띄운다.
 */
@Composable
fun ObjectDetectionTestScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val activity = context as? Activity
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA,
            ) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { hasCameraPermission = it },
    )

    // 실 시험은 가로 거치 → YOLO 학습 분포(가로 위주)와 매칭되도록 가로 모드 강제
    DisposableEffect(activity) {
        val originalOrientation = activity?.requestedOrientation
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        onDispose {
            if (activity != null && originalOrientation != null) {
                activity.requestedOrientation = originalOrientation
            }
        }
    }

    LaunchedEffect(Unit) {
        if (!hasCameraPermission) permissionLauncher.launch(Manifest.permission.CAMERA)
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            // onCheatingDetected = null → debouncing 카운트는 돌지만 VLM 호출 자체를 안 함
            CameraPreview(modifier = Modifier.fillMaxSize(), onCheatingDetected = null)
        } else {
            Button(
                onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.align(Alignment.Center),
            ) {
                Text("카메라 권한 요청")
            }
        }

        Button(
            onClick = onBack,
            modifier = Modifier.align(Alignment.TopStart),
        ) {
            Text("← 목록으로")
        }
    }
}
