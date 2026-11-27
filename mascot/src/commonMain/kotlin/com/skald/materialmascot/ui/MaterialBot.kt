package com.skald.materialmascot.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.unit.dp
import com.skald.materialmascot.config.MascotConfig
import com.skald.materialmascot.engine.*
import kotlinx.coroutines.isActive

/**
 * Renders the bot mascot using Compose Canvas.
 *
 * @param config Host-owned immutable configuration.
 * @param modifier Layout modifier.
 */
@Composable
fun MaterialBot(
    config: MascotConfig,
    modifier: Modifier = Modifier
) {
    if (!config.enabled) return

    var state by remember { mutableStateOf<BotState>(config.initialState) }
    var previousState by remember { mutableStateOf<BotState?>(null) }
    var stateEnterTime by remember { mutableStateOf<Long>(System.currentTimeMillis()) }

    // React to external state changes
    LaunchedEffect(config.state) {
        if (config.state != state) {
            previousState = state
            state = config.state
            stateEnterTime = System.currentTimeMillis()
        }
    }

    // Drive animation frames
    var timeMs by remember { mutableStateOf<Long>(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            withFrameNanos { _ ->
                timeMs = System.currentTimeMillis()
            }
        }
    }

    Canvas(
        modifier = modifier.size(config.size)
    ) {
        val diameter = size.minDimension
        val baseRadius = diameter / 2f
        val center = Offset(diameter / 2f, diameter / 2f)

        val frame = BotEngine.sample(
            timeMs = timeMs,
            state = state,
            previousState = previousState,
            stateEnterTimeMs = stateEnterTime,
            baseRadius = baseRadius,
            center = center,
            color = config.color,
            reducedMotion = !config.motion
        )

        withTransform({
            scale(frame.popScale, frame.popScale, center)
        }) {
            drawBodyShadow(frame.bodyPath, frame.color)
            drawBody(frame.bodyPath, frame.color)
            drawEye(frame.leftEye)
            drawEye(frame.rightEye)
        }
    }
}

private fun DrawScope.drawBody(pathPoints: List<Offset>, color: Color) {
    if (pathPoints.size < 3) return
    val path = Path().apply {
        moveTo(pathPoints[0].x, pathPoints[0].y)
        for (i in 1 until pathPoints.size) {
            lineTo(pathPoints[i].x, pathPoints[i].y)
        }
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawBodyShadow(pathPoints: List<Offset>, baseColor: Color) {
    if (pathPoints.size < 3) return
    val shadowColor = baseColor.copy(alpha = 0.12f)
    val path = Path().apply {
        moveTo(pathPoints[0].x + 2f, pathPoints[0].y + 4f)
        for (i in 1 until pathPoints.size) {
            lineTo(pathPoints[i].x + 2f, pathPoints[i].y + 4f)
        }
        close()
    }
    drawPath(path = path, color = shadowColor)
}

private fun DrawScope.drawEye(eye: EyeGeometry) {
    rotate(degrees = eye.tiltDegrees, pivot = eye.center) {
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(
                eye.center.x - eye.width / 2f,
                eye.center.y - eye.height / 2f
            ),
            size = Size(eye.width, eye.height),
            cornerRadius = CornerRadius(eye.cornerRadius, eye.cornerRadius),
            alpha = eye.alpha
        )
    }
}
