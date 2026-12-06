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
