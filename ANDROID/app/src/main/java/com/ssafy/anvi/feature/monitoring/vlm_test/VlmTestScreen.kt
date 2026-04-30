package com.ssafy.anvi.feature.monitoring.vlm_test

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ssafy.anvi.core.ai.AnviQueryGenerator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VlmTestScreen(
    viewModel: VlmViewModel = viewModel()
) {
    val queryGenerator = remember { AnviQueryGenerator() }
    val scrollState = rememberScrollState()

    // 시뮬레이터 입력 상태들
    var objName by remember { mutableStateOf("스마트폰") }
    var xPos by remember { mutableFloatStateOf(0.8f) }
    var yPos by remember { mutableFloatStateOf(0.9f) }
    var gazeDirection by remember { mutableStateOf("우측 하단 이탈") }
    var duration by remember { mutableIntStateOf(4) }
    
    var generatedPrompt by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(scrollState),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "🤖 ANVI VLM 테스트 베드",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        Text(
            text = viewModel.message,
            color = if (viewModel.isInitializing) Color.Blue else Color.Gray,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // 1. 모델 제어 섹션
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("실행 제어", fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                Button(
                    onClick = { viewModel.initializeVlm() },
                    enabled = !viewModel.isInitializing,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (viewModel.isInitializing) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                    else Text("VLM 엔진 초기화 (최초 실행)")
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 2. YOLO 시뮬레이터 섹션
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("YOLO 탐지 시뮬레이터", fontWeight = FontWeight.Bold)
                
                TextField(value = objName, onValueChange = { objName = it }, label = { Text("객체 이름") }, modifier = Modifier.fillMaxWidth())
                
                Text("객체 위치 X: ${String.format(Locale.US, "%.2f", xPos)}")
                Slider(value = xPos, onValueChange = { xPos = it })
                
                Text("객체 위치 Y: ${String.format(Locale.US, "%.2f", yPos)}")
                Slider(value = yPos, onValueChange = { yPos = it })

                TextField(value = gazeDirection, onValueChange = { gazeDirection = it }, label = { Text("시선 방향") }, modifier = Modifier.fillMaxWidth())
                
                Text("지속 시간: $duration 초")
                Slider(value = duration.toFloat(), onValueChange = { duration = it.toInt() }, valueRange = 1f..10f)

                Spacer(modifier = Modifier.height(8.dp))
                
                Button(
                    onClick = { generatedPrompt = queryGenerator.generate(objName, xPos, yPos, gazeDirection, duration) },
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Text("쿼리 문장 생성하기 (Gemma4.md 로직)")
                }
            }
        }

        if (generatedPrompt.isNotEmpty()) {
            Spacer(modifier = Modifier.height(16.dp))
            OutlinedCard(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("생성된 프롬프트:", fontWeight = FontWeight.SemiBold)
                    Text(generatedPrompt, fontSize = 14.sp)
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    Button(
                        onClick = { viewModel.checkProctoring(generatedPrompt) },
                        enabled = !viewModel.isThinking,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        if (viewModel.isThinking) CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp))
                        else Text("Gemma에게 판별 요청")
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // 3. 결과 출력 섹션
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("VLM 분석 결과", fontWeight = FontWeight.Bold)
                Divider(modifier = Modifier.padding(vertical = 8.dp))
                Text(viewModel.vlmResponse, fontSize = 15.sp)
            }
        }
        
        Spacer(modifier = Modifier.height(40.dp))
    }
}
