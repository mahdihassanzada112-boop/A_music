package com.amusic.core.theming

import android.graphics.Bitmap
import androidx.compose.material3.ColorScheme
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.amusic.core.common.AudioFrame
import com.amusic.core.common.BackgroundPalette
import com.amusic.core.common.BackgroundScene
import com.amusic.core.common.BackgroundStyle
import com.amusic.core.common.LookSetting
import com.amusic.core.common.colorMatrix
import com.amusic.core.common.renderBudget
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The studio background drawn into an ordinary canvas, for exporting. It moves with time but
 * not with the sound, so audio-drawing layers rest. Use from one thread at a time.
 */
class OffscreenBackground(
    private val scene: BackgroundScene,
    cover: Bitmap?,
    themeScheme: ColorScheme,
    private val width: Int,
    private val height: Int,
) {
    private val look = scene.look
    private val budget = renderBudget(fpsLimit = 30, batterySaver = false, lowEnd = false)
    private val matrix =
        colorMatrix(look[LookSetting.BRIGHTNESS], look[LookSetting.SATURATION], look[LookSetting.CONTRAST])
    private val filter = ColorFilter.colorMatrix(ColorMatrix(matrix))
    private val colors = layerColors(
        scene,
        themeBackgroundColors(themeScheme),
        cover?.let(::colorsOf).orEmpty(),
        matrix,
    )
    private val images = ArtworkImages(
        cover?.let(::readable)?.asImageBitmap(),
        cover?.takeIf { scene.visibleLayers.any { it.style == BackgroundStyle.BLUR } }
            ?.let { blur(it, (look[LookSetting.BLUR] * 10).roundToInt()).asImageBitmap() },
    )
    private val motion = BackgroundMotion()
    private val path = Path()
    private val scope = CanvasDrawScope()
    private var lastSeconds = 0f

    init {
        // Lets everything fade in before the first frame.
        repeat(30) { motion.advance(AudioFrame.SILENCE, scene, true, 0.1f) }
    }

    /** [seconds] since the start of the video; call with rising values. */
    fun draw(canvas: android.graphics.Canvas, seconds: Float) {
        motion.advance(AudioFrame.SILENCE, scene, true, (seconds - lastSeconds).coerceIn(0f, 0.1f))
        lastSeconds = seconds
        // Sizes given in dp keep the proportions they have on a phone.
        val density = Density(min(width, height) / 390f)
        val size = Size(width.toFloat(), height.toFloat())
        scope.draw(density, LayoutDirection.Ltr, Canvas(canvas), size) {
            drawRect(Color(0xFF07070C))
            for (layer in scene.visibleLayers) {
                val layerColors = colors.getValue(layer.style)
                drawBackgroundLayer(
                    LayerPaint(
                        layer = layer,
                        colors = layerColors,
                        alpha = layer.opacity,
                        look = look,
                        budget = budget,
                        filter = filter,
                        tint = layerColors.first().takeIf { layer.palette != BackgroundPalette.AUTO },
                    ),
                    motion, images, path,
                )
            }
            drawRect(Color.Black.copy(alpha = 0.24f))
        }
    }
}
