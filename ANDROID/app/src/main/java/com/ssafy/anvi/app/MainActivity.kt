package com.ssafy.anvi.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.ssafy.anvi.core.designsystem.theme.ANVITheme
import com.ssafy.anvi.feature.monitoring.presentation.MonitoringScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ANVITheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
        ANDROID/app/src/main/java/com/ssafy/anvi/app/MainActivity.kt
                    Box(modifier = Modifier.padding(innerPadding)) {
                        com.ssafy.anvi.ui.vlm.VlmTestScreen()
                    }
                    MonitoringScreen(modifier = Modifier.padding(innerPadding))
        ANDROID/app/src/main/java/com/ssafy/anvi/app/MainActivity.kt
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
