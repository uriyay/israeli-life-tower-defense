package com.example.helloworld

import android.content.pm.ActivityInfo
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import kotlinx.coroutines.delay

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        setContent { TowerDefenseApp() }
    }
}

@Composable
private fun TowerDefenseApp() {
    val engine = remember { GameEngine() }
    var frame by remember { mutableStateOf(0) }
    LaunchedEffect(engine) {
        var last = 0L
        while (true) {
            val now = System.nanoTime()
            if (last != 0L) engine.update(((now - last) / 1_000_000_000f).coerceAtMost(0.05f))
            last = now
            frame++
            delay(16L)
        }
    }
    MaterialTheme {
        Box(Modifier.fillMaxSize().background(Color(0xFF111827))) { GameScreen(engine, frame) }
    }
}
