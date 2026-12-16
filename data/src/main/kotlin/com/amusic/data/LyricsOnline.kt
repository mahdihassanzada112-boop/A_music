package com.amusic.data

import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject

/** Looks timed lyrics up on LRCLIB, a free public lyrics database. Nothing but the song's tags is sent. */
internal object LyricsOnline {
    private const val BASE = "https://lrclib.net/api"
    private const val MAX_BYTES = 1_000_000

    private fun enc(value: String) = URLEncoder.encode(value, "UTF-8")

    fun exactUrl(title: String, artist: String, album: String, durationMs: Long): String {
        val parts = mutableListOf("track_name=${enc(title)}", "artist_name=${enc(artist)}")
        if (album.isNotBlank()) parts += "album_name=${enc(album)}"
        if (durationMs > 0) parts += "duration=${(durationMs + 500) / 1000}"
        return "$BASE/get?" + parts.joinToString("&")
    }

    fun searchUrl(title: String, artist: String): String =
        "$BASE/search?track_name=${enc(title)}" + if (artist.isNotBlank()) "&artist_name=${enc(artist)}" else ""

    /** Synced text when there is any, else plain text, else null. */
    fun pick(entry: JSONObject): String? {
        if (entry.optBoolean("instrumental")) return null
        val synced = entry.optString("syncedLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        val plain = entry.optString("plainLyrics", "").takeIf { it.isNotBlank() && it != "null" }
        return synced ?: plain
    }

    /** The best entry of a search result: one with timing, closest in length to [durationMs]. */
    fun pickFromSearch(results: JSONArray, durationMs: Long): String? {
        var best: JSONObject? = null
        var bestGap = Long.MAX_VALUE
        for (i in 0 until results.length()) {
            val entry = results.optJSONObject(i) ?: continue
            val text = pick(entry) ?: continue
            val timed = entry.optString("syncedLyrics", "").isNotBlank() && text == entry.optString("syncedLyrics")
            if (!timed) continue
            val gap = if (durationMs > 0 && entry.has("duration")) {
                kotlin.math.abs((entry.optDouble("duration") * 1000).toLong() - durationMs)
            } else {
                0L
            }
            // Songs more than 5 s off are most likely another recording.
            if (durationMs > 0 && gap > 5_000) continue
            if (gap < bestGap) {
                best = entry
                bestGap = gap
            }
        }
        return best?.let(::pick)
    }

    /** null when the address answers 404; throws [IOException] on network trouble. */
    private fun get(address: String): String? {
        val connection = URL(address).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 15_000
            connection.setRequestProperty("User-Agent", "A-Music/0.10 (https://github.com/mahdihassanzada112-boop/A_music)")
            val code = connection.responseCode
            if (code == 404) return null
            if (code !in 200..299) throw IOException("HTTP $code")
            val out = java.io.ByteArrayOutputStream()
            connection.inputStream.use { input ->
                val buffer = ByteArray(8_192)
                while (out.size() < MAX_BYTES) {
                    val read = input.read(buffer)
                    if (read < 0) break
                    out.write(buffer, 0, read)
                }
            }
            return out.toString(Charsets.UTF_8.name())
        } finally {
            connection.disconnect()
        }
    }

    /** The lyrics text, or null when the database has none for this song. */
    fun find(title: String, artist: String, album: String, durationMs: Long): String? {
        try {
            if (artist.isNotBlank()) {
                get(exactUrl(title, artist, album, durationMs))?.let { body ->
                    pick(JSONObject(body))?.let { return it }
                }
            }
            val body = get(searchUrl(title, artist)) ?: return null
            return pickFromSearch(JSONArray(body), durationMs)
        } catch (e: JSONException) {
            return null
        }
    }
}
