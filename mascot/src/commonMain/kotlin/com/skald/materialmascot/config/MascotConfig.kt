package com.skald.materialmascot.config

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.skald.materialmascot.engine.BotState

/**
 * Host-owned immutable configuration for the Material Bot mascot.
 *
 * All fields are immutable so this can be backed by DataStore,
 * ViewModel state, or any other settings system.
 *
 * @param enabled Whether the mascot is visible.
 * @param state Current emotional/operational state.
 * @param initialState The state shown on first composition.
 * @param color Body fill color. Recommended: near-black (0xFF1A1A1A) for Grok-like contrast.
 * @param size Canvas size in dp. Default 64dp.
 * @param motion If false, disables decorative transitions but keeps life
 *               (breath, gaze drift, blinking) per accessibility guidelines.
 */
@Immutable
data class MascotConfig(
    val enabled: Boolean = true,
    val state: BotState = BotState.Idle,
    val initialState: BotState = BotState.Idle,
    val color: Color = Color(0xFF1A1A1A),
    val size: Dp = 64.dp,
    val motion: Boolean = true
)
