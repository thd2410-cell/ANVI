package com.ssafy.anvi.feature.monitoring.presentation

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.ui.vlm.VlmViewModel
import com.ssafy.anvi.core.ai.AnviQueryGenerator
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun MonitoringScreen(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val launcher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { granted ->
            hasCameraPermission = granted
        }
    )

    // VLM 통합: ViewModel 생성 및 Query Generator 주입
    val vlmViewModel: VlmViewModel = viewModel()
    val queryGenerator = remember { AnviQueryGenerator() }

    LaunchedEffect(key1 = true) {
        if (!hasCameraPermission) {
            launcher.launch(Manifest.permission.CAMERA)
        }
        // 화면에 진입하자마자 백그라운드에서 2.5GB Gemma 모델을 GPU 메모리로 로딩 시작
        vlmViewModel.initializeVlm()
    }

    Box(modifier = modifier.fillMaxSize()) {
        if (hasCameraPermission) {
            CameraPreview(
                modifier = Modifier.fillMaxSize(),
                onCheatingDetected = { detection, gaze ->
                    // VLM이 이미 이전 사진을 보고 생각 중(진행 중)이라면 무시하여 엔진 중복 에러(Session Exists) 방지
                    if (vlmViewModel.isThinking) {
                        return@CameraPreview false // VLM이 바쁘므로 요청 거절 (다음 프레임 재시도 유도)
                    }

                    // 1. 객체의 중심 좌표 계산 (0.0~1.0)
                    val centerX = (detection.xmin + detection.xmax) / 2f
                    val centerY = (detection.ymin + detection.ymax) / 2f
                    
                    // 2. AnviQueryGenerator로 동적 질문 생성 (실시간 시선 정보 연동)
                    val prompt = queryGenerator.generate(
                        objectName = detection.className,
                        x = centerX,
                        y = centerY,
                        gazeDir = gaze, 
                        duration = 1 
                    )
                    
                    // 3. 생성된 프롬프트를 VLM에 던져 판독 요청
                    vlmViewModel.checkProctoring(prompt)
                    
                    true // 요청 성공적 수락
                },
                onIdentityMismatch = {
                    // 신원 불일치 감지 시 VLM에게 특별 확인 요청
                    if (!vlmViewModel.isThinking) {
                        vlmViewModel.checkProctoring("경고: 응시자의 안면 골격 구조가 기존 등록 데이터와 일치하지 않습니다. 대리 시험이나 타인의 개입이 의심됩니다. 현재 상황을 정밀 판독해주세요.")
                    }
                }
            )
            
            // 앞으로 여기에 YOLO 바운딩 박스를 그릴 OverlayView가 들어갈 예정입니다.
            Text(
                text = if (vlmViewModel.isInitializing) "Gemma VLM 로딩 중..." else "Monitoring Active",
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                color = Color.White
            )
            
            // VLM 분석 중 이거나 분석이 끝난 경우 결과를 하단에 표시
            if (vlmViewModel.isThinking || (vlmViewModel.vlmResponse != "VLM 답변이 여기에 표시됩니다." && vlmViewModel.vlmResponse.isNotEmpty())) {
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(16.dp)
                        .fillMaxWidth()
                        .background(Color(0xCC000000))
                        .padding(16.dp)
                ) {
                    Text(
                        text = if (vlmViewModel.isThinking) "🤖 Gemma가 상황을 판독하고 있습니다..." else "📝 VLM 분석 결과:\n${vlmViewModel.vlmResponse}",
                        color = Color.White,
                        fontSize = 14.sp
                    )
                }
            }
            
        } else {
            Button(
                onClick = { launcher.launch(Manifest.permission.CAMERA) },
                modifier = Modifier.align(Alignment.Center)
            ) {
                Text(text = "Camera Permission Required")
            }
        }
    }
}
