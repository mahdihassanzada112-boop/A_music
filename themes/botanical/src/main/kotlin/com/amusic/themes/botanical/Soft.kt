package com.amusic.themes.botanical

import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** A raised surface: a dark shadow below and a light one above. Android 8 draws it flat. */
@Composable
internal fun Modifier.raised(corner: Dp): Modifier {
    val fill = MaterialTheme.colorScheme.surface
    val dark = fill.luminance() < 0.5f
    val low = Color.Black.copy(alpha = if (dark) 0.45f else 0.18f)
    val high = Color.White.copy(alpha = if (dark) 0.08f else 0.9f)
    return drawBehind {
        drawIntoCanvas { canvas ->
            val paint = Paint()
            val native = paint.asFrameworkPaint()
            native.color = fill.toArgb()
            val radius = corner.toPx()
            listOf(5.dp.toPx() to low, -4.dp.toPx() to high).forEach { (shift, shade) ->
                native.setShadowLayer(11.dp.toPx(), shift, shift, shade.toArgb())
                canvas.drawRoundRect(0f, 0f, size.width, size.height, radius, radius, paint)
            }
        }
    }
}

/** Three simple blooms, drawn for this theme. */
@Composable
internal fun Flowers(modifier: Modifier) {
    Canvas(modifier) {
        fun bloom(x: Float, y: Float, r: Float, petals: Color) {
            val centre = Offset(size.width * x, size.height * y)
            val radius = size.height * r
            drawLine(Color(0xFF5F7A45), centre, Offset(centre.x, size.height), strokeWidth = 3.dp.toPx())
            repeat(5) {
                rotate(it * 72f, centre) {
                    drawCircle(petals, radius * 0.6f, Offset(centre.x, centre.y - radius * 0.7f))
                }
            }
            drawCircle(Color(0xFFE5B23C), radius * 0.35f, centre)
        }
        bloom(0.22f, 0.36f, 0.22f, Color(0xFFE79AA8))
        bloom(0.52f, 0.66f, 0.12f, Color(0xFFC4483F))
        bloom(0.8f, 0.3f, 0.14f, Color(0xFF8F6AA8))
    }
}
