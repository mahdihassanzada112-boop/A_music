package com.amusic.features.video

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.text.TextUtils
import com.amusic.core.common.ParsedLyrics
import com.amusic.core.common.VideoFormat
import com.amusic.core.common.videoLayout
import com.amusic.core.theming.OffscreenBackground

/**
 * Draws the video one frame at a time into the same bitmap. [lyrics] must be synced. Not
 * thread safe: the preview and the export each make their own.
 */
class FrameRenderer(
    private val format: VideoFormat,
    private val title: String,
    private val artist: String,
    private val cover: Bitmap?,
    private val lyrics: ParsedLyrics?,
    private val lyricsOffsetMs: Long,
    private val background: OffscreenBackground?,
    private val accent: Int,
) {
    private val layout = videoLayout(format, lyrics != null)
    private val frame = Bitmap.createBitmap(format.width, format.height, Bitmap.Config.ARGB_8888)
    private val canvas = Canvas(frame)
    private val width = format.width.toFloat()
    private val height = format.height.toFloat()

    /** Used when the studio background is off. */
    private val plain = Paint().apply {
        shader = LinearGradient(
            0f, 0f, 0f, height,
            intArrayOf(blend(accent, Color.BLACK, 0.35f), blend(accent, Color.BLACK, 0.85f)),
            null, Shader.TileMode.CLAMP,
        )
    }
    private val coverPaint = cover?.let { source ->
        // A software copy: hardware bitmaps cannot be drawn on this canvas.
        val readable = source.copy(Bitmap.Config.ARGB_8888, false)
        val side = layout.coverSize.toFloat()
        val scale = side / minOf(readable.width, readable.height)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(readable, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(
                    Matrix().apply {
                        setScale(scale, scale)
                        postTranslate(
                            layout.coverX - (readable.width * scale - side) / 2,
                            layout.coverY - (readable.height * scale - side) / 2,
                        )
                    },
                )
            }
        }
    }
    private val titleText = text(title, 42f, Color.WHITE, bold = true, lines = 2)
    private val artistText = text(artist, 28f, FADED, bold = false, lines = 1)
    private val lineCache = HashMap<Pair<Int, Boolean>, StaticLayout>()

    /** [positionMs] is the place in the song, [seconds] the time since the video began. */
    fun render(positionMs: Long, seconds: Float): Bitmap {
        if (background != null) background.draw(canvas, seconds)
        else canvas.drawRect(0f, 0f, width, height, plain)
        drawCover()
        var y = layout.titleY.toFloat()
        y += draw(titleText, y) + 8
        draw(artistText, y)
        drawLyrics(positionMs)
        return frame
    }

    private fun drawCover() {
        val left = layout.coverX.toFloat()
        val top = layout.coverY.toFloat()
        val bounds = RectF(left, top, left + layout.coverSize, top + layout.coverSize)
        val corner = layout.coverSize * 0.08f
        val paint = coverPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blend(accent, Color.BLACK, 0.5f) }
        canvas.drawRoundRect(bounds, corner, corner, paint)
        if (coverPaint == null) {
            val note = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = layout.coverSize * 0.4f
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText("♪", bounds.centerX(), bounds.centerY() + note.textSize / 3, note)
        }
    }

    /** The line being sung, with the one before and after it. */
    private fun drawLyrics(positionMs: Long) {
        val parsed = lyrics ?: return
        var y = (layout.lyricsY ?: return).toFloat()
        val active = parsed.activeIndex(positionMs, lyricsOffsetMs)
        for (index in active - 1..active + 1) {
            val line = parsed.lines.getOrNull(index)
            val current = index == active
            if (line == null || line.text.isEmpty()) {
                y += 48
                continue
            }
            val shown = lineCache.getOrPut(index to current) {
                if (current) text(line.text, 40f, Color.WHITE, bold = true, lines = 3)
                else text(line.text, 28f, FADED, bold = false, lines = 1)
            }
            y += draw(shown, y) + 20
        }
    }

    private fun text(value: String, size: Float, color: Int, bold: Boolean, lines: Int): StaticLayout {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            textSize = size
            isFakeBoldText = bold
            setShadowLayer(6f, 0f, 2f, 0x99000000.toInt())
        }
        return StaticLayout.Builder.obtain(value, 0, value.length, paint, layout.textWidth)
            .setAlignment(Layout.Alignment.ALIGN_CENTER)
            .setMaxLines(lines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()
    }

    /** Returns the height drawn. */
    private fun draw(text: StaticLayout, y: Float): Int {
        canvas.save()
        canvas.translate(layout.textX.toFloat(), y)
        text.draw(canvas)
        canvas.restore()
        return text.height
    }

    private companion object {
        const val FADED = 0xB3FFFFFF.toInt()

        fun blend(from: Int, to: Int, amount: Float): Int {
            fun mix(a: Int, b: Int) = (a + (b - a) * amount).toInt()
            return Color.rgb(
                mix(Color.red(from), Color.red(to)),
                mix(Color.green(from), Color.green(to)),
                mix(Color.blue(from), Color.blue(to)),
            )
        }
    }
}
