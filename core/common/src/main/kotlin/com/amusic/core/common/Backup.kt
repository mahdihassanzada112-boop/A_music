package com.amusic.core.common

/**
 * What identifies a song across installs and phones: its title, artist and length to the
 * second. Song ids of the media database may differ, so a backup keeps both.
 */
fun backupKey(title: String, artist: String, durationMs: Long): String =
    "${title.trim().lowercase()}|${artist.trim().lowercase()}|${(durationMs + 500) / 1000}"
