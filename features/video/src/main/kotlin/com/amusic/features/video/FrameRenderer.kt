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
import android.text.TextDirectionHeuristics
import android.text.TextUtils
import com.amusic.core.common.ParsedLyrics
import com.amusic.core.common.VideoFormat
import com.amusic.core.common.VideoStyle
import com.amusic.core.common.lyricAlpha
import com.amusic.core.common.lyricFocus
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
    private val photo: Bitmap? = null,
    private val style: VideoStyle = VideoStyle.CLASSIC,
    private val songDurationMs: Long = 0,
) {
    /** The new styles need timed lyrics; without them the original layout is used. */
    private val styled = style != VideoStyle.CLASSIC && lyrics != null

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
    /** The background picture, centred and cropped to fill the frame. */
    private val photoPaint = photo?.let { source ->
        val readable = source.copy(Bitmap.Config.ARGB_8888, false)
        val scale = maxOf(width / readable.width, height / readable.height)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(readable, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(
                    Matrix().apply {
                        setScale(scale, scale)
                        postTranslate((width - readable.width * scale) / 2, (height - readable.height * scale) / 2)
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
        if (photoPaint != null) {
            canvas.drawRect(0f, 0f, width, height, photoPaint)
            // Darkens the picture so the white text stays readable.
            canvas.drawRect(0f, 0f, width, height, Paint().apply { color = 0x70000000 })
        } else if (background != null) background.draw(canvas, seconds)
        else canvas.drawRect(0f, 0f, width, height, plain)
        if (styled) {
            drawStyled(positionMs)
            return frame
        }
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

    // ---- Styled layouts: header with a small cover, progress line, lines that glide past. ----

    private val margin = if (format == VideoFormat.LANDSCAPE) 72f else 48f
    private val headerCover = if (format == VideoFormat.LANDSCAPE) 84f else 96f
    private val headerTop = if (format == VideoFormat.PORTRAIT) 90f else margin
    private val headerBottom = headerTop + headerCover
    private val barY = if (style == VideoStyle.MINIMAL) headerBottom + 28f else height - 140f
    private val regionTop = if (style == VideoStyle.MINIMAL) barY + 36f else headerBottom + 36f
    private val regionBottom = if (style == VideoStyle.MINIMAL) height - 60f else barY - 40f
    private val anchorY = regionTop + (regionBottom - regionTop) * (if (style == VideoStyle.CLEAN) 0.18f else 0.26f)
    private val lyricSize = when {
        style == VideoStyle.GLASS -> 46f
        format == VideoFormat.LANDSCAPE -> 44f
        else -> 40f
    }
    private val textWidthStyled = (width - 2 * margin).toInt()
    private val lineGap = 26f
    private val styledLines = HashMap<Int, StaticLayout>()

    private val headerCoverPaint = cover?.let { source ->
        val readable = source.copy(Bitmap.Config.ARGB_8888, false)
        val scale = headerCover / minOf(readable.width, readable.height)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(readable, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(
                    Matrix().apply {
                        setScale(scale, scale)
                        postTranslate(
                            margin - (readable.width * scale - headerCover) / 2,
                            headerTop - (readable.height * scale - headerCover) / 2,
                        )
                    },
                )
            }
        }
    }

    private fun styledText(value: String, size: Float, bold: Boolean, maxLines: Int, wide: Int) =
        StaticLayout.Builder.obtain(
            value, 0, value.length,
            TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.WHITE
                textSize = size
                isFakeBoldText = bold
            },
            wide,
        )
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setTextDirection(TextDirectionHeuristics.FIRSTSTRONG_LTR)
            .setMaxLines(maxLines)
            .setEllipsize(TextUtils.TruncateAt.END)
            .build()

    private fun drawStyled(positionMs: Long) {
        // A light veil keeps white text readable over bright backgrounds.
        canvas.drawRect(0f, 0f, width, height, Paint().apply { color = 0x30000000 })
        drawHeader()
        drawProgress(positionMs)
        drawStyledLyrics(positionMs)
    }

    private fun drawHeader() {
        val bounds = RectF(margin, headerTop, margin + headerCover, headerTop + headerCover)
        val paint = headerCoverPaint ?: Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blend(accent, Color.BLACK, 0.5f) }
        canvas.drawRoundRect(bounds, 12f, 12f, paint)
        val x = margin + headerCover + 24f
        val wide = (width - x - margin - 120f).toInt().coerceAtLeast(100)
        val name = styledText(title, 34f, true, 1, wide)
        val by = styledText(artist, 26f, false, 1, wide).also { it.paint.alpha = 190 }
        val top = headerTop + (headerCover - name.height - by.height - 4f) / 2
        canvas.save(); canvas.translate(x, top); name.draw(canvas); canvas.restore()
        canvas.save(); canvas.translate(x, top + name.height + 4f); by.draw(canvas); canvas.restore()
    }

    private fun drawProgress(positionMs: Long) {
        val total = songDurationMs.coerceAtLeast(1)
        val done = (positionMs.toFloat() / total).coerceIn(0f, 1f)
        val left = margin
        val right = width - margin
        val track = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeWidth = 6f }
        track.color = 0x4DFFFFFF
        canvas.drawLine(left, barY, right, barY, track)
        track.color = Color.WHITE
        canvas.drawLine(left, barY, left + (right - left) * done, barY, track)
        if (style != VideoStyle.MINIMAL) {
            val label = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xB3FFFFFF.toInt(); textSize = 24f }
            canvas.drawText(clock(positionMs), left, barY + 40f, label)
            label.textAlign = Paint.Align.RIGHT
            canvas.drawText("-" + clock((total - positionMs).coerceAtLeast(0)), right, barY + 40f, label)
        }
    }

    private fun clock(ms: Long): String {
        val seconds = (ms / 1000).coerceAtLeast(0)
        return "%d:%02d".format(seconds / 60, seconds % 60)
    }

    private fun lineLayout(parsed: ParsedLyrics, index: Int): StaticLayout? {
        val line = parsed.lines.getOrNull(index) ?: return null
        val text = if (line.text.isEmpty()) "♪" else line.text
        return styledLines.getOrPut(index) { styledText(text, lyricSize, true, 4, textWidthStyled) }
    }

    /** Lines sit one under another and the whole column glides up as the song moves on. */
    private fun drawStyledLyrics(positionMs: Long) {
        val parsed = lyrics ?: return
        val active = parsed.activeIndex(positionMs, lyricsOffsetMs)
        val activeStart = parsed.lines.getOrNull(active)?.timeMs?.plus(lyricsOffsetMs) ?: 0L
        val focus = lyricFocus(active, positionMs - activeStart)
        fun heightOf(i: Int) = (lineLayout(parsed, i)?.height ?: 60) + lineGap
        // Offset of a line's top from the focus, summed over the lines between them.
        val base = kotlin.math.floor(focus).toInt()
        val frac = focus - base
        for (i in base - 6..base + 10) {
            var from = 0f
            if (i >= base) {
                for (j in base until i) from += heightOf(j)
            } else {
                for (j in i until base) from -= heightOf(j)
            }
            val y = anchorY + from - frac * heightOf(base)
            val layoutOfLine = lineLayout(parsed, i) ?: continue
            if (parsed.lines[i].text.isEmpty()) continue
            val bottom = y + layoutOfLine.height
            if (bottom < regionTop || y > regionBottom) continue
            var alpha = lyricAlpha(i - focus)
            // Fade out towards the edges of the lyric area.
            alpha *= ((y - regionTop + 40f) / 90f).coerceIn(0f, 1f)
            alpha *= ((regionBottom - bottom + 40f) / 90f).coerceIn(0f, 1f)
            val paint = layoutOfLine.paint
            paint.alpha = (alpha * 255).toInt().coerceIn(0, 255)
            if (style == VideoStyle.GLASS && i - focus in -0.5f..0.5f) {
                paint.setShadowLayer(24f * alpha, 0f, 0f, 0xCCFFFFFF.toInt())
            } else {
                paint.setShadowLayer(0f, 0f, 0f, 0)
            }
            canvas.save()
            canvas.translate(margin, y)
            layoutOfLine.draw(canvas)
            canvas.restore()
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
