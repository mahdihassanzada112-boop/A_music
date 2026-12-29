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
    style: VideoStyle = VideoStyle.CLASSIC,
    private val songDurationMs: Long = 0,
) {
    /** The glass bar only exists upright; other shapes get the glass look. */
    private val style = if (style.uprightOnly && format != VideoFormat.PORTRAIT) VideoStyle.GLASS else style
    private val panel = this.style == VideoStyle.PANEL

    /** The other upright glass looks, drawn by [drawGlass]. */
    private val glass = this.style == VideoStyle.CENTER || this.style == VideoStyle.CARDS || this.style == VideoStyle.CARD

    /** The new styles need timed lyrics, except the bar, which then simply has no lyrics part. */
    private val styled = this.style != VideoStyle.CLASSIC && (lyrics != null || panel || glass)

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
        if (panel) {
            drawPanel(positionMs)
            return frame
        }
        if (glass) {
            drawGlass(positionMs)
            return frame
        }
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

    private val margin = if (panel) 26f else if (format == VideoFormat.LANDSCAPE) 72f else 48f
    private val headerCover = if (format == VideoFormat.LANDSCAPE) 84f else 96f
    private val headerTop = if (format == VideoFormat.PORTRAIT) 90f else margin
    private val headerBottom = headerTop + headerCover
    private val barY = if (style == VideoStyle.MINIMAL) headerBottom + 28f else height - 140f
    private val regionTop = if (panel) 880f else if (style == VideoStyle.MINIMAL) barY + 36f else headerBottom + 36f
    private val regionBottom = if (panel) height - 70f else if (style == VideoStyle.MINIMAL) height - 60f else barY - 40f
    private val anchorY = if (panel) regionTop + 20f else regionTop + (regionBottom - regionTop) * (if (style == VideoStyle.CLEAN) 0.18f else 0.26f)
    private val lyricSize = when {
        panel -> 25f
        style == VideoStyle.GLASS -> 46f
        format == VideoFormat.LANDSCAPE -> 44f
        else -> 40f
    }
    private val barWidth = width * 0.42f
    private val textWidthStyled = ((if (panel) barWidth else width) - 2 * margin).toInt()
    private val lineGap = if (panel) 14f else 26f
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

    // ---- Glass bar: a frosted capsule over a sharp full-frame picture. ----

    /** The picture behind everything: the background picture, or else the cover. */
    private val backdrop: Bitmap? = (photo ?: cover)?.let { it.copy(Bitmap.Config.ARGB_8888, false) }

    private fun cropFill(source: Bitmap) = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
        val scale = maxOf(width / source.width, height / source.height)
        shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(
                Matrix().apply {
                    setScale(scale, scale)
                    postTranslate((width - source.width * scale) / 2, (height - source.height * scale) / 2)
                },
            )
        }
    }

    private val sharpPaint = backdrop?.let { cropFill(it) }

    /** A small blurred copy, stretched by the shader to the full frame. */
    private val blurPaint = backdrop?.let { source ->
        val w = 180
        val h = (w.toFloat() * source.height / source.width).toInt().coerceAtLeast(1)
        val small = Bitmap.createScaledBitmap(source, w, h, true)
        val pixels = IntArray(w * h)
        small.getPixels(pixels, 0, w, 0, 0, w, h)
        cropFill(Bitmap.createBitmap(com.amusic.core.common.boxBlur(pixels, w, h, 5), w, h, Bitmap.Config.ARGB_8888))
    }

    private val barPath = android.graphics.Path().apply {
        val r = barWidth / 2
        addRoundRect(
            RectF(0f, 0f, barWidth, height),
            floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f),
            android.graphics.Path.Direction.CW,
        )
    }

    private val circleCover = cover?.let { source ->
        val readable = source.copy(Bitmap.Config.ARGB_8888, false)
        val diameter = barWidth - 2 * margin - 36f
        val scale = diameter / minOf(readable.width, readable.height)
        Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(readable, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(
                    Matrix().apply {
                        setScale(scale, scale)
                        postTranslate(
                            (barWidth - diameter) / 2 - (readable.width * scale - diameter) / 2,
                            COVER_TOP - (readable.height * scale - diameter) / 2,
                        )
                    },
                )
            }
        }
    }

    private fun drawPanel(positionMs: Long) {
        // Behind: the sharp picture, or the plain colours when there is none.
        if (sharpPaint != null) {
            canvas.drawRect(0f, 0f, width, height, sharpPaint)
            canvas.drawRect(0f, 0f, width, height, Paint().apply { color = 0x1F000000 })
        } else canvas.drawRect(0f, 0f, width, height, plain)
        // The bar: the same picture blurred, a light veil and a thin edge.
        canvas.save()
        canvas.clipPath(barPath)
        if (blurPaint != null) canvas.drawRect(0f, 0f, barWidth, height, blurPaint)
        canvas.drawRect(0f, 0f, barWidth, height, Paint().apply { color = 0x1AFFFFFF })
        canvas.restore()
        canvas.drawPath(
            barPath,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2f
                color = 0x48FFFFFF
            },
        )
        val inner = barWidth - 2 * margin
        val centre = barWidth / 2
        // The round cover.
        val diameter = inner - 36f
        val middle = COVER_TOP + diameter / 2
        if (circleCover != null) canvas.drawCircle(centre, middle, diameter / 2, circleCover)
        else canvas.drawCircle(centre, middle, diameter / 2, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blend(accent, Color.BLACK, 0.5f) })
        var y = COVER_TOP + diameter + 36f
        val name = styledText(title, 30f, true, 2, inner.toInt())
        canvas.save(); canvas.translate(margin, y); name.draw(canvas); canvas.restore()
        y += name.height + 4f
        val by = styledText(artist, 24f, false, 1, inner.toInt()).also { it.paint.alpha = 205 }
        canvas.save(); canvas.translate(margin, y); by.draw(canvas); canvas.restore()
        y += by.height + 26f
        // Progress line with its knob and the times.
        val total = songDurationMs.coerceAtLeast(1)
        val done = (positionMs.toFloat() / total).coerceIn(0f, 1f)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeWidth = 4f }
        line.color = 0x66FFFFFF
        canvas.drawLine(margin, y, barWidth - margin, y, line)
        line.color = Color.WHITE
        canvas.drawLine(margin, y, margin + inner * done, y, line)
        canvas.drawCircle(margin + inner * done, y, 8f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 18f }
        canvas.drawText(clock(positionMs), margin, y + 28f, small)
        small.textAlign = Paint.Align.RIGHT
        canvas.drawText(clock(total), barWidth - margin, y + 28f, small)
        y += 78f
        drawControls(centre, y)
        // Lyrics at the bottom of the bar.
        if (lyrics != null) {
            val heading = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 32f; isFakeBoldText = true }
            canvas.drawText("Lyrics", margin, regionTop - 20f, heading)
            drawStyledLyrics(positionMs)
        }
    }

    /** The cover filling [rect], cropped to fit. */
    private fun coverFill(rect: RectF): Paint {
        val source = cover?.copy(Bitmap.Config.ARGB_8888, false)
            ?: return Paint(Paint.ANTI_ALIAS_FLAG).apply { color = blend(accent, Color.BLACK, 0.5f) }
        val scale = maxOf(rect.width() / source.width, rect.height() / source.height)
        return Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(source, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(
                    Matrix().apply {
                        setScale(scale, scale)
                        postTranslate(
                            rect.left - (source.width * scale - rect.width()) / 2,
                            rect.top - (source.height * scale - rect.height()) / 2,
                        )
                    },
                )
            }
        }
    }

    /** A card of frosted glass: the blurred picture, a light veil and a thin edge. */
    private fun drawGlassCard(rect: RectF, radius: Float) {
        val path = android.graphics.Path().apply { addRoundRect(rect, radius, radius, android.graphics.Path.Direction.CW) }
        canvas.save()
        canvas.clipPath(path)
        if (blurPaint != null) canvas.drawRect(rect, blurPaint)
        canvas.drawRect(rect, Paint().apply { color = 0x33000000 })
        canvas.restore()
        canvas.drawPath(
            path,
            Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f; color = 0x48FFFFFF },
        )
    }

    private fun drawLine(left: Float, right: Float, y: Float, positionMs: Long) {
        val total = songDurationMs.coerceAtLeast(1)
        val done = (positionMs.toFloat() / total).coerceIn(0f, 1f)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeCap = Paint.Cap.ROUND; strokeWidth = 5f; color = 0x66FFFFFF }
        canvas.drawLine(left, y, right, y, line)
        line.color = Color.WHITE
        canvas.drawLine(left, y, left + (right - left) * done, y, line)
        canvas.drawCircle(left + (right - left) * done, y, 9f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        val small = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 20f }
        canvas.drawText(clock(positionMs), left, y + 32f, small)
        small.textAlign = Paint.Align.RIGHT
        canvas.drawText("-" + clock((total - positionMs).coerceAtLeast(0)), right, y + 32f, small)
    }

    /** The line before, the one being sung and the one after, from [x] and [top]; returns the end. */
    private fun drawThreeLines(x: Float, top: Float, wide: Int, positionMs: Long, size: Float): Float {
        val parsed = lyrics ?: return top
        val active = parsed.activeIndex(positionMs, lyricsOffsetMs)
        var y = top
        for (index in active - 1..active + 1) {
            val text = parsed.lines.getOrNull(index)?.text.orEmpty()
            if (text.isEmpty()) { y += size; continue }
            val current = index == active
            val layoutLine = styledText(text, if (current) size else size * 0.78f, current, 2, wide)
            if (!current) layoutLine.paint.alpha = 140
            canvas.save(); canvas.translate(x, y); layoutLine.draw(canvas); canvas.restore()
            y += layoutLine.height + 14f
        }
        return y
    }

    /** Centred, cards and card: over the sharp picture, as the glass views of the player. */
    private fun drawGlass(positionMs: Long) {
        if (sharpPaint != null) {
            canvas.drawRect(0f, 0f, width, height, sharpPaint)
            val veil = if (this.style == VideoStyle.CENTER) 0x55000000 else 0x1F000000
            canvas.drawRect(0f, 0f, width, height, Paint().apply { color = veil })
        } else canvas.drawRect(0f, 0f, width, height, plain)
        val side = 60f
        when (style) {
            VideoStyle.CENTER -> {
                val wide = (width - 2 * side).toInt()
                val centred = { value: String, size: Float, bold: Boolean ->
                    StaticLayout.Builder.obtain(
                        value, 0, value.length,
                        TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = size; isFakeBoldText = bold },
                        wide,
                    ).setAlignment(Layout.Alignment.ALIGN_CENTER).setMaxLines(2).setEllipsize(TextUtils.TruncateAt.END).build()
                }
                val name = centred(title, 46f, true)
                val by = centred(artist, 30f, false).also { it.paint.alpha = 210 }
                var y = 470f
                canvas.save(); canvas.translate(side, y); name.draw(canvas); canvas.restore()
                y += name.height + 10f
                canvas.save(); canvas.translate(side, y); by.draw(canvas); canvas.restore()
                y += by.height + 50f
                drawLine(side, width - side, y, positionMs)
                drawControls(width / 2, y + 120f)
                val sung = lyrics?.let { parsed ->
                    parsed.lines.getOrNull(parsed.activeIndex(positionMs, lyricsOffsetMs))?.text
                }.orEmpty()
                if (sung.isNotEmpty()) {
                    val line = centred(sung, 38f, true)
                    canvas.save(); canvas.translate(side, 1040f); line.draw(canvas); canvas.restore()
                }
            }
            VideoStyle.CARD -> {
                val card = RectF(side, 250f, width - side, 1060f)
                drawGlassCard(card, 56f)
                val pad = 30f
                val art = RectF(card.left + pad, card.top + pad, card.right - pad, card.top + pad + (card.width() - 2 * pad))
                canvas.drawRoundRect(art, 36f, 36f, coverFill(art))
                val inner = (card.width() - 2 * pad).toInt()
                var y = art.bottom + 26f
                val name = styledText(title, 36f, true, 1, inner)
                canvas.save(); canvas.translate(card.left + pad, y); name.draw(canvas); canvas.restore()
                y += name.height + 2f
                val by = styledText(artist, 26f, false, 1, inner).also { it.paint.alpha = 200 }
                canvas.save(); canvas.translate(card.left + pad, y); by.draw(canvas); canvas.restore()
                y += by.height + 40f
                drawLine(card.left + pad, card.right - pad, y, positionMs)
                drawControls(width / 2, y + 100f)
            }
            else -> { // CARDS
                val card = RectF(side, 110f, width - side, 780f)
                drawGlassCard(card, 52f)
                val pad = 28f
                val art = RectF(card.left + pad, card.top + pad, card.right - pad, card.top + pad + 330f)
                canvas.drawRoundRect(art, 30f, 30f, coverFill(art))
                val inner = (card.width() - 2 * pad).toInt()
                var y = art.bottom + 20f
                val name = styledText(title, 34f, true, 1, inner)
                canvas.save(); canvas.translate(card.left + pad, y); name.draw(canvas); canvas.restore()
                y += name.height + 2f
                val by = styledText(artist, 25f, false, 1, inner).also { it.paint.alpha = 200 }
                canvas.save(); canvas.translate(card.left + pad, y); by.draw(canvas); canvas.restore()
                y += by.height + 36f
                drawLine(card.left + pad, card.right - pad, y, positionMs)
                drawControls(width / 2, y + 96f)
                val lyricsCard = RectF(side, 810f, width - side, 1170f)
                drawGlassCard(lyricsCard, 44f)
                val heading = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 28f; isFakeBoldText = true }
                canvas.drawText("LYRICS", lyricsCard.left + pad, lyricsCard.top + 56f, heading)
                drawThreeLines(lyricsCard.left + pad, lyricsCard.top + 84f, inner, positionMs, 32f)
            }
        }
    }

    private fun drawControls(centre: Float, y: Float) {
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        // Play button: a white disc with two dark bars (the song is playing).
        canvas.drawCircle(centre, y, 30f, white)
        val dark = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFF15171B.toInt() }
        canvas.drawRoundRect(centre - 11f, y - 14f, centre - 3f, y + 14f, 2f, 2f, dark)
        canvas.drawRoundRect(centre + 3f, y - 14f, centre + 11f, y + 14f, 2f, 2f, dark)
        // Previous and next: a bar and a triangle each.
        fun skip(x: Float, direction: Float) {
            val path = android.graphics.Path().apply {
                moveTo(x - 11f * direction, y - 14f)
                lineTo(x + 11f * direction, y)
                lineTo(x - 11f * direction, y + 14f)
                close()
            }
            canvas.drawPath(path, white)
            canvas.drawRect(
                minOf(x + 13f * direction, x + 17f * direction), y - 14f,
                maxOf(x + 13f * direction, x + 17f * direction), y + 14f, white,
            )
        }
        skip(centre - 76f, -1f)
        skip(centre + 76f, 1f)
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
        const val COVER_TOP = 240f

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
