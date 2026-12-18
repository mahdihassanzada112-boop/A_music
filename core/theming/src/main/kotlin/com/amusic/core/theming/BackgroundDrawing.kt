package com.amusic.core.theming

import android.graphics.Camera
import android.graphics.Matrix
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.amusic.core.common.BackgroundLayer
import com.amusic.core.common.BackgroundStyle
import com.amusic.core.common.LookSetting
import com.amusic.core.common.BackgroundLook
import com.amusic.core.common.RenderBudget
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

private const val TAU = (PI * 2).toFloat()

/** The cover, ready to draw: sharp for the 3D card and blurred for the backdrop. */
internal class ArtworkImages(val sharp: ImageBitmap?, val blurred: ImageBitmap?)

/** What one layer is drawn with. [colors] always holds at least four, already adjusted. */
internal class LayerPaint(
    val layer: BackgroundLayer,
    val colors: List<Color>,
    /** Layer opacity after the overall transparency. */
    val alpha: Float,
    val look: BackgroundLook,
    val budget: RenderBudget,
    val filter: ColorFilter?,
    /** The color to wash artwork with, when the layer has its own palette. */
    val tint: Color?,
) {
    val intensity get() = layer.intensity
    val glow get() = if (budget.glow) look[LookSetting.GLOW] else 0f

    fun color(index: Int, alpha: Float = 1f) =
        colors[index.mod(colors.size)].copy(alpha = (alpha * this.alpha).coerceIn(0f, 1f))

    /** How many of [normal] things to draw. */
    fun count(normal: Int) = (normal * look[LookSetting.DENSITY] * budget.detail).roundToInt().coerceAtLeast(1)
}

/** A fixed pseudo-random number in 0..1, so particles need no stored state. */
private fun noise(index: Int, salt: Int): Float {
    var x = index * 374_761_393 + salt * 668_265_263
    x = (x xor (x ushr 13)) * 1_274_126_177
    return ((x xor (x ushr 16)) and 0xFFFF) / 65_535f
}

private fun DrawScope.glowSpot(center: Offset, radius: Float, color: Color, blend: BlendMode = BlendMode.SrcOver) {
    if (radius <= 0f) return
    drawCircle(
        Brush.radialGradient(listOf(color, color.copy(alpha = 0f)), center, radius),
        radius, center, blendMode = blend,
    )
}

internal fun DrawScope.drawBackgroundLayer(
    paint: LayerPaint,
    motion: BackgroundMotion,
    art: ArtworkImages,
    path: Path,
) {
    val t = motion.phase(paint.layer.style)
    when (paint.layer.style) {
        BackgroundStyle.DYNAMIC -> dynamicColors(paint)
        BackgroundStyle.BLUR -> blurredArt(paint, art)
        BackgroundStyle.SOLID -> solid(paint)
        BackgroundStyle.MESH -> mesh(paint, motion, t)
        BackgroundStyle.AURORA -> aurora(paint, motion, t, path)
        BackgroundStyle.WAVEFORM -> waveform(paint, motion, t, path)
    }
}

private fun DrawScope.dynamicColors(p: LayerPaint) {
    val dim = (0.75f - p.intensity * 0.3f).coerceIn(0.2f, 0.75f)
    drawRect(
        Brush.verticalGradient(
            listOf(
                lerp(p.color(0), Color.Black, dim * 0.6f).copy(alpha = p.alpha),
                lerp(p.color(1), Color.Black, dim).copy(alpha = p.alpha),
                lerp(p.color(2), Color.Black, 0.85f).copy(alpha = p.alpha),
            ),
        ),
    )
    val reach = size.maxDimension * 0.55f
    glowSpot(Offset(size.width * 0.85f, size.height * 0.12f), reach, p.color(1, 0.45f * p.intensity))
    glowSpot(Offset(size.width * 0.1f, size.height * 0.7f), reach, p.color(3, 0.3f * p.intensity))
}

private fun DrawScope.cover(image: ImageBitmap, zoom: Float, alpha: Float, filter: ColorFilter?) {
    val scale = max(size.width / image.width, size.height / image.height) * zoom
    val width = (image.width * scale).roundToInt()
    val height = (image.height * scale).roundToInt()
    drawImage(
        image,
        dstOffset = IntOffset(((size.width - width) / 2).roundToInt(), ((size.height - height) / 2).roundToInt()),
        dstSize = IntSize(width, height),
        alpha = alpha,
        colorFilter = filter,
    )
}

private fun DrawScope.blurredArt(p: LayerPaint, art: ArtworkImages) {
    val image = art.blurred
    // Without a cover there is still a soft backdrop.
    if (image == null) {
        dynamicColors(p)
        return
    }
    clipRect {
        // Intensity is depth: how far the picture is pushed in and how dark its edges are.
        cover(image, 1f + p.intensity * 0.2f, p.alpha, p.filter)
    }
    p.tint?.let { drawRect(it.copy(alpha = 0.35f * p.alpha)) }
    drawRect(
        Brush.radialGradient(
            listOf(Color.Transparent, Color.Black.copy(alpha = (0.5f * p.intensity * p.alpha).coerceIn(0f, 1f))),
            center, size.maxDimension * 0.75f,
        ),
    )
}

private fun DrawScope.solid(p: LayerPaint) {
    val base = p.color(0)
    val shade = (p.intensity - 1f)
    val adjusted = if (shade >= 0f) lerp(base, Color.White, shade * 0.25f) else lerp(base, Color.Black, -shade)
    drawRect(adjusted.copy(alpha = p.alpha))
}

private fun DrawScope.mesh(p: LayerPaint, m: BackgroundMotion, t: Float) {
    for (i in 0 until 6) {
        val speed = 0.12f + noise(i, 1) * 0.18f
        val center = Offset(
            size.width * (0.5f + 0.55f * sin(t * speed + noise(i, 2) * TAU)),
            size.height * (0.5f + 0.52f * cos(t * speed * 0.8f + noise(i, 3) * TAU)),
        )
        val radius = size.maxDimension * (0.28f + 0.18f * noise(i, 4)) * (1f + m.bass * 0.18f)
        glowSpot(center, radius, p.color(i, 0.75f * p.intensity))
    }
}

private fun DrawScope.aurora(p: LayerPaint, m: BackgroundMotion, t: Float, path: Path) {
    val steps = (28 * p.budget.detail).toInt().coerceAtLeast(10)
    for (ribbon in 0 until 4) {
        val top = size.height * (0.08f + ribbon * 0.11f)
        val height = size.height * (0.3f + 0.05f * ribbon) * (1f + m.bass * 0.25f)
        val wave = size.height * 0.07f * p.intensity
        path.reset()
        fun edge(i: Int): Float {
            val x = i / steps.toFloat()
            return top + wave * sin(x * (3.1f + ribbon) + t * (0.35f + ribbon * 0.08f)) +
                wave * 0.6f * sin(x * (7.3f - ribbon) - t * 0.22f + ribbon * 2f)
        }
        path.moveTo(0f, edge(0))
        for (i in 1..steps) path.lineTo(size.width * i / steps, edge(i))
        for (i in steps downTo 0) {
            path.lineTo(size.width * i / steps, edge(i) + height * (0.88f + 0.12f * sin(i * 0.22f + t * 0.5f + ribbon)))
        }
        path.close()
        val strength = (0.5f + 0.25f * sin(t * 0.3f + ribbon * 1.7f)) * p.intensity
        drawPath(
            path,
            Brush.verticalGradient(
                0f to Color.Transparent,
                0.25f to p.color(ribbon, 0.65f * strength),
                1f to Color.Transparent,
                startY = top - wave * 1.6f,
                endY = top + height + wave,
            ),
            blendMode = BlendMode.Screen,
        )
    }
}

private fun DrawScope.waveform(p: LayerPaint, m: BackgroundMotion, t: Float, path: Path) {
    val points = m.wave.size
    for (line in 0 until 3) {
        val middle = size.height * (0.5f + (line - 1) * 0.07f)
        val reach = size.height * (0.22f - line * 0.04f) * p.intensity
        path.reset()
        for (i in 0 until points) {
            val x = i / (points - 1f)
            val envelope = sin(x * PI.toFloat())
            val sample = m.wave[(i + line * 5) % points]
            // A slow swell keeps the line alive in quiet passages.
            val y = middle + envelope * (sample * reach + sin(x * 9f + t * 1.2f + line * 2f) * reach * 0.1f)
            if (i == 0) path.moveTo(0f, y) else path.lineTo(x * size.width, y)
        }
        val width = (2.5f - line * 0.6f).dp.toPx()
        if (p.glow > 0f) {
            drawPath(path, p.color(line, 0.22f * p.glow), style = Stroke(width * 5f, cap = StrokeCap.Round))
        }
        drawPath(path, p.color(line, 1f - line * 0.2f), style = Stroke(width, cap = StrokeCap.Round))
    }
}
