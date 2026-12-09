package com.amusic.features.online

import com.amusic.core.common.OnlineTrack
import com.amusic.core.common.onlineTrack
import com.amusic.core.common.parseClockDuration
import java.io.IOException
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser

data class PodcastInfo(val title: String, val author: String, val feedUrl: String, val artworkUrl: String?)

class Feed(val title: String, val image: String?, val episodes: List<OnlineTrack>)

private const val MAX_EPISODES = 100

private inline fun JSONArray.forEachObject(action: (JSONObject) -> Unit) {
    for (i in 0 until length()) optJSONObject(i)?.let(action)
}

fun parseStations(json: String): List<OnlineTrack> {
    val stations = mutableListOf<OnlineTrack>()
    JSONArray(json).forEachObject { item ->
        val url = item.optString("url_resolved").ifEmpty { item.optString("url") }.trim()
        val name = item.optString("name").trim()
        if (url.startsWith("http") && name.isNotEmpty()) {
            val details = listOf(
                item.optString("countrycode"),
                item.optString("tags").split(',').firstOrNull().orEmpty(),
                item.optInt("bitrate").takeIf { it > 0 }?.let { "$it kbps" }.orEmpty(),
            ).filter { it.isNotBlank() }.joinToString(" · ")
            stations += onlineTrack(url, name, details, item.optString("favicon").ifEmpty { null })
        }
    }
    return stations
}

/** Tracks from Jamendo's API; fails with its own message when the key is refused. */
fun parseJamendo(json: String): List<OnlineTrack> {
    val root = JSONObject(json)
    val headers = root.optJSONObject("headers")
    if (headers?.optString("status") == "failed") {
        throw IOException(headers.optString("error_message").ifEmpty { "Jamendo refused the request" })
    }
    val tracks = mutableListOf<OnlineTrack>()
    root.optJSONArray("results")?.forEachObject { item ->
        val url = item.optString("audio")
        if (url.startsWith("http")) {
            tracks += onlineTrack(
                url,
                item.optString("name"),
                item.optString("artist_name"),
                item.optString("image").ifEmpty { item.optString("album_image") }.ifEmpty { null },
                item.optLong("duration") * 1_000,
            )
        }
    }
    return tracks
}

fun parsePodcastSearch(json: String): List<PodcastInfo> {
    val found = mutableListOf<PodcastInfo>()
    JSONObject(json).optJSONArray("results")?.forEachObject { item ->
        val feed = item.optString("feedUrl")
        if (feed.startsWith("http")) {
            found += PodcastInfo(
                item.optString("collectionName"),
                item.optString("artistName"),
                feed,
                item.optString("artworkUrl600").ifEmpty { item.optString("artworkUrl100") }.ifEmpty { null },
            )
        }
    }
    return found
}

private class RawEpisode(val title: String, val url: String, val durationMs: Long, val image: String?)

/** Reads an RSS podcast feed from a parser that has not been advanced. */
fun parseFeed(parser: XmlPullParser): Feed {
    var title = ""
    var image: String? = null
    val raw = mutableListOf<RawEpisode>()
    var inItem = false
    var inChannelImage = false
    var itemTitle = ""
    var enclosure: String? = null
    var duration = 0L
    var itemImage: String? = null
    var event = parser.eventType
    while (event != XmlPullParser.END_DOCUMENT && raw.size < MAX_EPISODES) {
        if (event == XmlPullParser.START_TAG) {
            when (parser.name) {
                "item" -> {
                    inItem = true
                    itemTitle = ""
                    enclosure = null
                    duration = 0
                    itemImage = null
                }
                "title" -> {
                    val text = parser.nextText().trim()
                    if (inItem) itemTitle = text else if (!inChannelImage && title.isEmpty()) title = text
                }
                "image" -> if (!inItem) inChannelImage = true
                "url" -> if (inChannelImage) {
                    val text = parser.nextText().trim()
                    if (image == null) image = text
                }
                "itunes:image" -> {
                    val href = parser.getAttributeValue(null, "href")
                    if (inItem) itemImage = href else if (image == null) image = href
                }
                "enclosure" -> if (inItem) {
                    val type = parser.getAttributeValue(null, "type").orEmpty()
                    if (type.isEmpty() || type.startsWith("audio")) enclosure = parser.getAttributeValue(null, "url")
                }
                "itunes:duration" -> if (inItem) duration = parseClockDuration(parser.nextText())
            }
        } else if (event == XmlPullParser.END_TAG) {
            when (parser.name) {
                "image" -> inChannelImage = false
                "item" -> {
                    inItem = false
                    enclosure?.trim()?.takeIf { it.startsWith("http") }
                        ?.let { raw += RawEpisode(itemTitle, it, duration, itemImage) }
                }
            }
        }
        event = parser.next()
    }
    return Feed(
        title,
        image,
        raw.map { onlineTrack(it.url, it.title.ifEmpty { title }, title, it.image ?: image, it.durationMs) },
    )
}
