package com.amusic.core.theming

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.amusic.core.common.VisualizerColor
import com.amusic.core.common.VisualizerSettings
import com.amusic.core.common.VisualizerStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

private const val TURN = (2 * PI).toFloat()

internal fun DrawScope.drawVisualizer(motion: VisualizerMotion, settings: VisualizerSettings, accent: Color) {
    val paint = Paint(settings, accent)
    when (settings.style) {
        VisualizerStyle.BARS -> bars(motion, paint)
        VisualizerStyle.CIRCULAR -> circular(motion, paint)
    }
}

private class Paint(val settings: VisualizerSettings, private val accent: Color) {
    /** The color at [place], 0 to 1 across the drawing. */
    fun at(place: Float): Color = when (settings.color) {
        VisualizerColor.THEME -> accent
        VisualizerColor.AMBER -> Color(0xFFFFA726)
        VisualizerColor.CYAN -> Color(0xFF00BCD4)
        VisualizerColor.MAGENTA -> Color(0xFFE040A0)
        VisualizerColor.GREEN -> Color(0xFF43C463)
        VisualizerColor.RAINBOW -> Color.hsv(place.coerceIn(0f, 1f) * 300f, 0.75f, 0.95f)
    }

    /** A level after the intensity setting. */
    fun scale(level: Float) = (level * settings.intensity).coerceIn(0f, 1f)

    fun alpha(base: Float) = (base * settings.intensity).coerceIn(0f, 1f)
}

private fun DrawScope.bars(motion: VisualizerMotion, paint: Paint) {
    val count = motion.levels.size
    val slot = size.width / count
    val thickness = slot * 0.68f
    for (i in 0 until count) {
        val height = maxOf(thickness / 2, size.height * 0.92f * paint.scale(motion.levels[i]))
        drawRoundRect(
            paint.at(i / (count - 1f)),
            Offset(i * slot + (slot - thickness) / 2, size.height - height),
            Size(thickness, height),
            CornerRadius(thickness / 2),
        )
    }
}

private fun DrawScope.circular(motion: VisualizerMotion, paint: Paint) {
    val radius = size.minDimension * 0.26f
    val reach = size.minDimension * 0.22f
    val count = motion.levels.size * 2
    for (i in 0 until count) {
        // Mirrored, so the ring joins without a seam.
        val band = if (i < motion.levels.size) i else count - 1 - i
        val angle = TURN * i / count - TURN / 4
        val direction = Offset(cos(angle), sin(angle))
        drawLine(
            paint.at(band / (motion.levels.size - 1f)),
            center + direction * radius,
            center + direction * (radius + 2.dp.toPx() + reach * paint.scale(motion.levels[band])),
            strokeWidth = TURN * radius / count * 0.55f,
            cap = StrokeCap.Round,
        )
    }
}

private fun average(values: FloatArray, from: Int, to: Int): Float {
    var sum = 0f
    for (i in from until to) sum += values[i]
    return sum / (to - from)
}
