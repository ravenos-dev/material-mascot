package com.skald.materialmascot.sample

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.skald.materialmascot.config.MascotConfig
import com.skald.materialmascot.engine.BotState
import com.skald.materialmascot.ui.MaterialBot
import kotlinx.coroutines.delay

/**
 * Example: Chat UI with a bot mascot that reacts to message states.
 */
@Composable
fun ChatWithBot() {
    var botState: BotState by remember { mutableStateOf(BotState.Idle) }
    var isTyping by remember { mutableStateOf(false) }

    // Simulate a conversation
    LaunchedEffect(Unit) {
        while (true) {
            delay(2000)
            botState = BotState.Listening
            delay(1500)
            botState = BotState.Thinking
            delay(2000)
            botState = BotState.Responding
            delay(1500)
            botState = BotState.Happy
            delay(2000)
            botState = BotState.Idle
        }
    }
        Column () {
            if (LocalInspectionMode.current) {
                // Render a placeholder shape/box inside Android Studio Preview
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .background(Color.Gray),
                    contentAlignment = Alignment.Center
                ) {
                    Text("Bot Placeholder")
                }
            } else {
                // Render the actual custom library mascot on a real device/emulator
                MaterialBot(
                    config = MascotConfig(
                        state = botState,
                        color = MaterialTheme.colorScheme.primary,
                        size = 120.dp,
                        motion = true
                    )
                )
            }

            // ... rest of your UI ...
        }

}

@Preview(showBackground = true, name = "fff")
@Composable
private fun PreviewChatWithBot() {
    ChatWithBot()
}

/**
 * Example: Accessibility-friendly version with reduced motion.
 */
@Composable
fun AccessibleBot(state: BotState) {
    MaterialBot(
        config = MascotConfig(
            state = state,
            color = Color(0xFF1A1A1A),
            size = 64.dp,
            motion = false // Respects system reduced-motion preference
        )
    )
}
