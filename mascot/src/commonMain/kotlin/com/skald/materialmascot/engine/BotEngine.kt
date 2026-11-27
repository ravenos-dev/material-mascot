package com.skald.materialmascot.engine

import androidx.compose.ui.geometry.Offset
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * Pure-function bot engine. Samples exact frame geometry for any timestamp.
 * No Compose dependencies except Offset.
 */
object BotEngine {

    private const val PATH_STEPS = 80
    private const val BLINK_DURATION_MS = 150f
    private const val TRANSITION_DURATION_MS = 400f
    private const val NOTIF_POP_OVERSHOOT = 1.14f

    /** Exponential ease-out: sharp start, gentle landing. No springs. */
    fun easeOut(t: Float, factor: Float = 4f): Float {
        val clamped = t.coerceIn(0f, 1f)
        return 1f - (1f - clamped).pow(factor)
    }

    /** Elastic ease-out for notification pop (the ONE exception). */
    fun elasticOut(t: Float): Float {
        val c4 = (2.0 * PI) / 3.0
        return when {
            t <= 0f -> 0f
            t >= 1f -> 1f
            else -> (2.0.pow(-10.0 * t) * sin((t * 10.0 - 0.75) * c4) + 1.0).toFloat()
        }
    }

    fun sample(
        timeMs: Long,
        state: BotState,
        previousState: BotState?,
        stateEnterTimeMs: Long,
        baseRadius: Float,
        center: Offset,
        color: androidx.compose.ui.graphics.Color,
        reducedMotion: Boolean = false
    ): BotFrame {
        val elapsed = (timeMs - stateEnterTimeMs).toFloat()
        val transitionProgress = if (previousState == null) 1f
        else (elapsed / TRANSITION_DURATION_MS).coerceIn(0f, 1f)
        val easedProgress = easeOut(transitionProgress)

        val bodyPath = buildBodyPath(
            center = center,
            baseRadius = baseRadius,
            fromProfile = previousState?.profile ?: state.profile,
            toProfile = state.profile,
            progress = easedProgress,
            timeMs = timeMs,
            reducedMotion = reducedMotion
        )

        val blink = blinkPhase(timeMs)

        val leftEye = computeEye(
            center = center,
            baseRadius = baseRadius,
            fromSpec = previousState?.leftEye ?: state.leftEye,
            toSpec = state.leftEye,
            progress = easedProgress,
            timeMs = timeMs,
            isLeft = true,
            blinkPhase = blink,
            reducedMotion = reducedMotion
        )

        val rightEye = computeEye(
            center = center,
            baseRadius = baseRadius,
            fromSpec = previousState?.rightEye ?: state.rightEye,
            toSpec = state.rightEye,
            progress = easedProgress,
            timeMs = timeMs,
            isLeft = false,
            blinkPhase = blink,
            reducedMotion = reducedMotion
        )

        val popScale = if (state == BotState.Notify && !reducedMotion) {
            val popElapsed = elapsed.coerceAtMost(600f)
            val popT = popElapsed / 600f
            1f + (NOTIF_POP_OVERSHOOT - 1f) * elasticOut(popT)
        } else 1f

        return BotFrame(
            bodyPath = bodyPath,
            leftEye = leftEye,
            rightEye = rightEye,
            color = color,
            popScale = popScale,
            state = state
        )
    }

    private fun buildBodyPath(
        center: Offset,
        baseRadius: Float,
        fromProfile: RadialProfile,
        toProfile: RadialProfile,
        progress: Float,
        timeMs: Long,
        reducedMotion: Boolean
    ): List<Offset> {
        val breath = if (reducedMotion) 0.0 else breathOffset(timeMs)
        val result = mutableListOf<Offset>()

        repeat(PATH_STEPS) { i ->
            val angle = (i / PATH_STEPS.toDouble()) * 2.0 * PI
            val fromR = fromProfile(angle.toFloat()).toDouble()
            val toR = toProfile(angle.toFloat()).toDouble()
            val profileR = fromR + (toR - fromR) * progress
            val r = baseRadius * profileR * (1.0 + breath)
            val x = center.x + (cos(angle) * r).toFloat()
            val y = center.y + (sin(angle) * r).toFloat()
            result.add(Offset(x, y))
        }
        return result
    }

    private fun breathOffset(timeMs: Long): Double {
        return sin(timeMs / 2800.0) * 0.003
    }

    private fun gazeDrift(timeMs: Long): Offset {
        val x = sin(timeMs / 3100.0) * 2.2 + sin(timeMs / 7300.0) * 0.8
        val y = cos(timeMs / 4200.0) * 1.4 + cos(timeMs / 9100.0) * 0.5
        return Offset(x.toFloat(), y.toFloat())
    }

    private fun blinkPhase(timeMs: Long): Float {
        val bucketSize = 4000L
        val bucket = timeMs / bucketSize
        val seed = bucket * 9301 + 49297
        val rand = ((seed % 1000) + 1000) % 1000 / 1000.0
        val blinkInBucket = rand < 0.15
        if (!blinkInBucket) return 0f

        val bucketStart = bucket * bucketSize
        val blinkStart = bucketStart + (rand * (bucketSize - BLINK_DURATION_MS.toLong())).toLong()
        val intoBlink = (timeMs - blinkStart).toFloat()
        if (intoBlink < 0f || intoBlink > BLINK_DURATION_MS) return 0f

        val t = intoBlink / BLINK_DURATION_MS
        return (1f - (2f * t - 1f).pow(2)).coerceIn(0f, 1f)
    }

    private fun computeEye(
        center: Offset,
        baseRadius: Float,
        fromSpec: EyeSpec,
        toSpec: EyeSpec,
        progress: Float,
        timeMs: Long,
        isLeft: Boolean,
        blinkPhase: Float,
        reducedMotion: Boolean
    ): EyeGeometry {
        val w = fromSpec.width + (toSpec.width - fromSpec.width) * progress
        val h = fromSpec.height + (toSpec.height - fromSpec.height) * progress
        val tilt = fromSpec.tilt + (toSpec.tilt - fromSpec.tilt) * progress
        val spacing = fromSpec.spacing + (toSpec.spacing - fromSpec.spacing) * progress

        val angle = if (isLeft) -0.55f else 0.55f
        val surfaceR = baseRadius * 0.82f
        val eyeCenterBase = Offset(
            center.x + (cos(angle.toDouble()) * surfaceR).toFloat(),
            center.y + (sin(angle.toDouble()) * surfaceR).toFloat()
        )

        val drift = if (reducedMotion) Offset.Zero else gazeDrift(timeMs)
        val eyeCenter = eyeCenterBase + drift + Offset(
            if (isLeft) -(spacing / 2f) else spacing / 2f,
            0f
        )

        val blinkedHeight = h * (1f - blinkPhase * 0.85f)

        return EyeGeometry(
            center = eyeCenter,
            width = w,
            height = blinkedHeight,
            cornerRadius = min(w, blinkedHeight) * 0.28f,
            tiltDegrees = tilt,
            alpha = 1f
        )
    }
}

/** Radial profile: angle (radians) -> radius multiplier. 1.0 = perfect circle. */
typealias RadialProfile = (Float) -> Float

fun profileCircle(): RadialProfile = { 1f }

fun profileHorizontalElongation(strength: Float = 0.18f): RadialProfile = { angle ->
    (1f + strength * cos(angle.toDouble()).toFloat())
}

fun profileVerticalElongation(strength: Float = 0.15f): RadialProfile = { angle ->
    (1f + strength * sin(angle.toDouble()).toFloat())
}

fun profileSquircle(power: Float = 4f): RadialProfile = { angle ->
    val ca = kotlin.math.abs(cos(angle.toDouble()))
    val sa = kotlin.math.abs(sin(angle.toDouble()))
    val denom = (ca.pow(power.toDouble()) + sa.pow(power.toDouble())).pow(1.0 / power)
    if (denom == 0.0) 1f else (1.0 / denom).toFloat()
}

fun lerpProfile(a: RadialProfile, b: RadialProfile, t: Float): RadialProfile = { angle ->
    a(angle) + (b(angle) - a(angle)) * t
}

data class BotFrame(
    val bodyPath: List<Offset>,
    val leftEye: EyeGeometry,
    val rightEye: EyeGeometry,
    val color: androidx.compose.ui.graphics.Color,
    val popScale: Float = 1f,
    val state: BotState
)

data class EyeGeometry(
    val center: Offset,
    val width: Float,
    val height: Float,
    val cornerRadius: Float,
    val tiltDegrees: Float,
    val alpha: Float
)

data class EyeSpec(
    val width: Float,
    val height: Float,
    val tilt: Float = -26f,
    val spacing: Float = 28f
)
