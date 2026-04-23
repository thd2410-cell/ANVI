package com.ssafy.anvi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.ssafy.anvi.core.ai.ModelDownloader
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.feature.monitoring.presentation.MonitoringScreen
import kotlinx.coroutines.launch
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ANVITheme {
                val context = androidx.compose.ui.platform.LocalContext.current
                var isModelReady by remember { 
                    val file = File(context.filesDir, "gemma-4-E2B-it.litertlm")
                    mutableStateOf(file.exists() && file.length() > 2_000_000_000L) 
                }
                var downloadProgress by remember { mutableStateOf(0) }
                var isDownloading by remember { mutableStateOf(false) }
                val scope = rememberCoroutineScope()

                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding).fillMaxSize(), contentAlignment = Alignment.Center) {
                        if (isModelReady) {
                            MonitoringScreen()
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(text = "AI 모델(2.5GB) 다운로드가 필요합니다.")
                                Spacer(modifier = Modifier.height(16.dp))
                                if (isDownloading) {
                                    LinearProgressIndicator(progress = { downloadProgress / 100f })
                                    Text(text = "다운로드 중... $downloadProgress%")
                                } else {
                                    Button(onClick = {
                                        isDownloading = true
                                        scope.launch {
                                            val success = ModelDownloader.downloadModel(context) { progress ->
                                                downloadProgress = progress
                                            }
                                            if (success) isModelReady = true
                                            isDownloading = false
                                        }
                                    }) {
                                        Text(text = "모델 다운로드 시작")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    ANVITheme {
        Greeting("Android")
    }
}
