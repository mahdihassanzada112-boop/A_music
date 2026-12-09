package com.amusic.features.online

import android.content.Context
import com.amusic.core.common.OnlineTrack
import com.amusic.core.common.onlineTrack
import org.json.JSONArray
import org.json.JSONObject

/** What the listener keeps from the internet: stations, podcasts and a Jamendo key. */
class OnlineStore(context: Context) {
    private val prefs = context.getSharedPreferences("online", Context.MODE_PRIVATE)

    var jamendoKey: String
        get() = prefs.getString("jamendo", "").orEmpty()
        set(value) = prefs.edit().putString("jamendo", value.trim()).apply()

    fun stations(): List<OnlineTrack> = read("stations") {
        onlineTrack(it.getString("url"), it.getString("title"), it.optString("artist"), it.optString("art").ifEmpty { null })
    }

    fun saveStations(stations: List<OnlineTrack>) = write("stations", stations) {
        JSONObject().put("url", it.url).put("title", it.title).put("artist", it.artist).put("art", it.artworkUrl.orEmpty())
    }

    fun podcasts(): List<PodcastInfo> = read("podcasts") {
        PodcastInfo(it.getString("title"), it.optString("author"), it.getString("feed"), it.optString("art").ifEmpty { null })
    }

    fun savePodcasts(podcasts: List<PodcastInfo>) = write("podcasts", podcasts) {
        JSONObject().put("title", it.title).put("author", it.author).put("feed", it.feedUrl).put("art", it.artworkUrl.orEmpty())
    }

    private fun <T> read(key: String, make: (JSONObject) -> T): List<T> = runCatching {
        val array = JSONArray(prefs.getString(key, "[]"))
        (0 until array.length()).map { make(array.getJSONObject(it)) }
    }.getOrDefault(emptyList())

    private fun <T> write(key: String, items: List<T>, encode: (T) -> JSONObject) {
        prefs.edit().putString(key, JSONArray(items.map(encode)).toString()).apply()
    }
}
