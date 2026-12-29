package com.amusic.core.common

enum class VideoFormat(val width: Int, val height: Int) {
    PORTRAIT(720, 1280),
    SQUARE(720, 720),
    LANDSCAPE(1280, 720),
}

/** The part of a song that goes into a video. */
data class VideoClip(val startMs: Long, val endMs: Long) {
    val lengthMs get() = endMs - startMs
}

/**
 * A null [lengthMs] means the whole song. A part keeps its length where possible: a start too
 * close to the end is moved back.
 */
fun videoClip(durationMs: Long, startMs: Long, lengthMs: Long?): VideoClip {
    val duration = durationMs.coerceAtLeast(1_000)
    if (lengthMs == null || lengthMs >= duration) return VideoClip(0, duration)
    val start = startMs.coerceIn(0, duration - lengthMs)
    return VideoClip(start, start + lengthMs)
}

/** The shortest part that can be picked by hand. */
const val MIN_CLIP_MS = 3_000L

/**
 * The part from [startMs] to [endMs] picked by hand: both stay inside the song, the start comes
 * first and the part is at least [MIN_CLIP_MS] long (or the whole song when that is shorter).
 */
fun videoClipBetween(durationMs: Long, startMs: Long, endMs: Long): VideoClip {
    val duration = durationMs.coerceAtLeast(1_000)
    val least = minOf(MIN_CLIP_MS, duration)
    val start = startMs.coerceIn(0, duration - least)
    return VideoClip(start, endMs.coerceIn(start + least, duration))
}

/** Where things go in the frame, in pixels. Text is centred in a column from [textX]. */
data class VideoLayout(
    val coverX: Int,
    val coverY: Int,
    val coverSize: Int,
    val textX: Int,
    val textWidth: Int,
    val titleY: Int,
    /** The top of the lyrics area, or null without lyrics. */
    val lyricsY: Int?,
)

fun videoLayout(format: VideoFormat, lyrics: Boolean): VideoLayout = when (format) {
    VideoFormat.PORTRAIT ->
        if (lyrics) VideoLayout(160, 130, 400, 48, 624, 570, 770)
        else VideoLayout(100, 270, 520, 48, 624, 840, null)
    VideoFormat.SQUARE ->
        if (lyrics) VideoLayout(235, 36, 250, 40, 640, 306, 440)
        else VideoLayout(160, 80, 400, 40, 640, 510, null)
    VideoFormat.LANDSCAPE ->
        if (lyrics) VideoLayout(80, 120, 400, 540, 680, 120, 320)
        else VideoLayout(100, 110, 500, 660, 540, 290, null)
}

/**
 * How the lyrics video looks. [CLASSIC] is the original centred layout; [PANEL] is a frosted
 * bar over a full picture and only exists upright (other shapes use [GLASS]).
 */
enum class VideoStyle {
    PANEL, CENTER, CARDS, CARD, GLASS, CLEAN, MINIMAL, CLASSIC;

    /** The glass looks made for an upright video; other shapes use [GLASS]. */
    val uprightOnly get() = this == PANEL || this == CENTER || this == CARDS || this == CARD
}

private const val SCROLL_MS = 450f

/**
 * Where the view is "looking" among the lyric lines: it moves from the previous line to the
 * active one over a short, eased glide after each line starts. [sinceStartMs] is the time since
 * the active line began.
 */
fun lyricFocus(active: Int, sinceStartMs: Long): Float {
    if (active < 0) return -1f
    val t = (sinceStartMs / SCROLL_MS).coerceIn(0f, 1f)
    val eased = t * t * (3f - 2f * t)
    return active - 1 + eased
}

/** Opacity of a line [distance] lines away from the focus: full at the focus, fading outwards. */
fun lyricAlpha(distance: Float): Float {
    val d = kotlin.math.abs(distance)
    return if (d <= 1f) 1f - 0.6f * d else (0.4f - 0.12f * (d - 1f)).coerceAtLeast(0.06f)
}
