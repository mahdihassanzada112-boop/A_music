package com.amusic.themes.arch

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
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

/** Rounded like a U: square above, a half circle below. */
internal val ArchShape = RoundedCornerShape(
    topStartPercent = 8, topEndPercent = 8, bottomEndPercent = 50, bottomStartPercent = 50,
)

/** A moon over mountains inside an arch, drawn for this theme. */
@Composable
internal fun Moonrise(modifier: Modifier) {
    Canvas(modifier) {
        drawRect(Color(0xFF14082E))
        drawCircle(Color(0xFFC855E8), size.height * 0.22f, Offset(size.width * 0.3f, size.height * 0.45f))
        fun ridge(color: Color, vararg points: Pair<Float, Float>) {
            val path = Path().apply {
                moveTo(0f, size.height)
                points.forEach { lineTo(size.width * it.first, size.height * it.second) }
                lineTo(size.width, size.height)
                close()
            }
            drawPath(path, color)
        }
        ridge(Color(0xFF3B1670), 0f to 0.8f, 0.25f to 0.52f, 0.45f to 0.74f, 0.7f to 0.46f, 1f to 0.72f)
        ridge(Color(0xFF1E0A45), 0f to 0.9f, 0.4f to 0.7f, 0.65f to 0.9f, 0.85f to 0.74f, 1f to 0.86f)
    }
}
