package com.skald.materialmascot.engine

/**
 * Emotional/operational states for the bot mascot.
 * Each state defines a body radial profile and eye geometry.
 *
 * Inspired by Grok Bot's stateful iconography:
 * - Idle: calm, breathing
 * - Listening: alert, slightly widened
 * - Thinking: elongated, focused eyes
 * - Responding: active, bright
 * - Alert: sharp horizontal stretch
 * - Happy: slight vertical bounce shape, wide eyes
 * - Confused: tilted asymmetry
 * - Sleepy: droopy eyes, vertical flattening
 * - Notify: pop animation trigger
 * - Working: orbital motion feel
 */
sealed class BotState(
    val name: String,
    val profile: RadialProfile,
    val leftEye: EyeSpec,
    val rightEye: EyeSpec
) {
    // --- Core States ---

    object Idle : BotState(
        name = "idle",
        profile = profileCircle(),
        leftEye = EyeSpec(width = 22f, height = 30f, tilt = -26f, spacing = 26f),
        rightEye = EyeSpec(width = 22f, height = 30f, tilt = -26f, spacing = 26f)
    )

    object Listening : BotState(
        name = "listening",
        profile = profileCircle(),
        leftEye = EyeSpec(width = 24f, height = 32f, tilt = -26f, spacing = 28f),
        rightEye = EyeSpec(width = 24f, height = 32f, tilt = -26f, spacing = 28f)
    )

    object Thinking : BotState(
        name = "thinking",
        profile = profileHorizontalElongation(strength = 0.12f),
        leftEye = EyeSpec(width = 18f, height = 26f, tilt = -26f, spacing = 30f),
        rightEye = EyeSpec(width = 18f, height = 26f, tilt = -26f, spacing = 30f)
    )

    object Responding : BotState(
        name = "responding",
        profile = profileHorizontalElongation(strength = 0.08f),
        leftEye = EyeSpec(width = 26f, height = 34f, tilt = -26f, spacing = 28f),
        rightEye = EyeSpec(width = 26f, height = 34f, tilt = -26f, spacing = 28f)
    )

    object Alert : BotState(
        name = "alert",
        profile = profileHorizontalElongation(strength = 0.22f),
        leftEye = EyeSpec(width = 16f, height = 24f, tilt = -26f, spacing = 32f),
        rightEye = EyeSpec(width = 16f, height = 24f, tilt = -26f, spacing = 32f)
    )

    object Happy : BotState(
        name = "happy",
        profile = profileVerticalElongation(strength = 0.10f),
        leftEye = EyeSpec(width = 20f, height = 28f, tilt = -32f, spacing = 24f),
        rightEye = EyeSpec(width = 20f, height = 28f, tilt = -20f, spacing = 24f)
    )

    object Confused : BotState(
        name = "confused",
        profile = lerpProfile(profileCircle(), profileHorizontalElongation(0.15f), 0.5f),
        leftEye = EyeSpec(width = 20f, height = 22f, tilt = -40f, spacing = 26f),
        rightEye = EyeSpec(width = 24f, height = 30f, tilt = -12f, spacing = 26f)
    )

    object Sleepy : BotState(
        name = "sleepy",
        profile = profileVerticalElongation(strength = -0.12f), // flatten vertically
        leftEye = EyeSpec(width = 22f, height = 10f, tilt = -26f, spacing = 26f),
        rightEye = EyeSpec(width = 22f, height = 10f, tilt = -26f, spacing = 26f)
    )

    object Notify : BotState(
        name = "notify",
        profile = profileCircle(),
        leftEye = EyeSpec(width = 28f, height = 36f, tilt = -26f, spacing = 28f),
        rightEye = EyeSpec(width = 28f, height = 36f, tilt = -26f, spacing = 28f)
    )

    object Working : BotState(
        name = "working",
        profile = profileSquircle(power = 5f),
        leftEye = EyeSpec(width = 20f, height = 20f, tilt = -26f, spacing = 30f),
        rightEye = EyeSpec(width = 20f, height = 20f, tilt = -26f, spacing = 30f)
    )

    companion object {
        val all = listOf(
            Idle, Listening, Thinking, Responding,
            Alert, Happy, Confused, Sleepy, Notify, Working
        )

        fun fromName(name: String): BotState =
            all.find { it.name.equals(name, ignoreCase = true) } ?: Idle
    }
}
