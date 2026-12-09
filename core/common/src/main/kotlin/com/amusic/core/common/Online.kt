package com.amusic.core.common

import java.net.URI

/** Something played from the internet: a radio station, a free track, an episode or a link. */
data class OnlineTrack(
    val id: Long,
    val url: String,
    val title: String,
    val artist: String,
    val artworkUrl: String?,
    /** 0 when unknown, as for a live station. */
    val durationMs: Long,
)

/** Negative, so it never meets the id of a song on the device. The same address, the same id. */
fun onlineId(url: String): Long = -((url.hashCode().toLong() and 0x7FFFFFFFL) + 1)

fun onlineTrack(url: String, title: String, artist: String = "", artworkUrl: String? = null, durationMs: Long = 0) =
    OnlineTrack(onlineId(url), url, title, artist, artworkUrl?.takeIf { it.startsWith("http") }, durationMs)

/** "1:02:03", "62:03" or "3723" as milliseconds; 0 for anything else. */
fun parseClockDuration(text: String?): Long {
    val parts = text?.trim()?.split(':') ?: return 0
    if (parts.size !in 1..3) return 0
    var seconds = 0.0
    for (part in parts) seconds = seconds * 60 + (part.trim().toDoubleOrNull()?.takeIf { it >= 0 } ?: return 0)
    return (seconds * 1000).toLong()
}

/** The first stream address in a .pls or .m3u playlist, or null. */
fun firstStreamUrl(playlist: String): String? {
    val file = Regex("(?i)^file\\d+=(.+)$")
    for (raw in playlist.lineSequence()) {
        val line = raw.trim()
        if (line.startsWith("#")) continue
        val candidate = file.find(line)?.groupValues?.get(1)?.trim() ?: line
        if (candidate.startsWith("http://", true) || candidate.startsWith("https://", true)) return candidate
    }
    return null
}

fun isPlaylistFile(url: String): Boolean {
    val path = url.substringBefore('?').lowercase()
    return path.endsWith(".pls") || path.endsWith(".m3u")
}

/** A readable name for a pasted address. */
fun titleFromUrl(url: String): String {
    val uri = runCatching { URI(url.trim()) }.getOrNull()
    val file = uri?.path.orEmpty().trimEnd('/').substringAfterLast('/').substringBeforeLast('.')
        .replace('-', ' ').replace('_', ' ').trim()
    return file.ifEmpty { uri?.host ?: url }
}

fun isWebAddress(text: String): Boolean {
    val value = text.trim()
    if (!(value.startsWith("http://", true) || value.startsWith("https://", true))) return false
    return runCatching { URI(value).host }.getOrNull()?.contains('.') == true
}
