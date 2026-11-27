package com.skald.materialmascot.preview

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import com.skald.materialmascot.config.MascotConfig
import com.skald.materialmascot.engine.BotState
import com.skald.materialmascot.ui.MaterialBot
import kotlinx.coroutines.delay

fun main() = application {
    Window(
        onCloseRequest = ::exitApplication,
        title = "Bot Preview",
        resizable = false
    ) {
        var state by remember { mutableStateOf<BotState>(BotState.Idle) }

        LaunchedEffect(Unit) {
            while (true) {
                delay(2000)
                state = BotState.Listening
                delay(1500)
                state = BotState.Thinking
                delay(2000)
                state = BotState.Responding
                delay(1500)
                state = BotState.Happy
                delay(2000)
                state = BotState.Idle
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF121212)),
            contentAlignment = Alignment.Center
        ) {
            MaterialBot(
                config = MascotConfig(
                    state = state,
                    color = Color(0xFF1A1A1A),
                    size = 200.dp,
                    motion = true
                )
            )
        }
    }
}
