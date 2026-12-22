package com.amusic.features.online

import android.content.Context
import android.util.Xml
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amusic.core.audio.PlayerController
import com.amusic.core.common.OnlineTrack
import com.amusic.core.common.firstStreamUrl
import com.amusic.core.common.isPlaylistFile
import com.amusic.core.common.isWebAddress
import com.amusic.core.common.onlineTrack
import com.amusic.core.common.titleFromUrl
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.StringReader
import java.net.URLEncoder
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class OnlineTab { RADIO, MUSIC, PODCASTS, LINK }
enum class RadioKind { POPULAR, PERSIAN, SAVED, SEARCH }

/** A list being fetched: [busy] while waiting, [failed] when the internet or the service said no. */
data class Page<T>(val items: List<T> = emptyList(), val busy: Boolean = false, val failed: Boolean = false, val message: String? = null)

private val RADIO_HOSTS = listOf("de1", "at1", "nl1").map { "https://$it.api.radio-browser.info" }

@HiltViewModel
class OnlineViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val player: PlayerController,
) : ViewModel() {
    private val store = OnlineStore(context)

    var tab by mutableStateOf(OnlineTab.RADIO)
    var radioKind by mutableStateOf(RadioKind.POPULAR)
        private set
    var radio by mutableStateOf(Page<OnlineTrack>())
        private set
    var stations by mutableStateOf(store.stations())
        private set

    var jamendoKey by mutableStateOf(store.jamendoKey)
        private set
    var music by mutableStateOf(Page<OnlineTrack>())
        private set

    var podcasts by mutableStateOf(store.podcasts())
        private set
    var podcastResults by mutableStateOf(Page<PodcastInfo>())
        private set
    var openPodcast by mutableStateOf<PodcastInfo?>(null)
        private set
    var episodes by mutableStateOf(Page<OnlineTrack>())
        private set

    var linkFailed by mutableStateOf(false)
        private set
    var linkBusy by mutableStateOf(false)
        private set

    private var radioJob: Job? = null
    private var musicJob: Job? = null
    private var podcastJob: Job? = null
    private var episodeJob: Job? = null

    init {
        loadRadio(RadioKind.POPULAR)
    }

    fun play(tracks: List<OnlineTrack>, index: Int) {
        val chosen = tracks.getOrNull(index) ?: return
        if (!isPlaylistFile(chosen.url)) {
            player.playOnline(tracks, index)
            return
        }
        // A station that points at a .pls/.m3u file: open it and play the stream inside.
        viewModelScope.launch {
            val stream = runCatching { withContext(Dispatchers.IO) { firstStreamUrl(Http.get(chosen.url)) } }.getOrNull()
            val fixed = if (stream == null) chosen else onlineTrack(stream, chosen.title, chosen.artist, chosen.artworkUrl)
            player.playOnline(listOf(fixed), 0)
        }
    }

    // ---- radio
    fun loadRadio(kind: RadioKind, query: String = "") {
        radioKind = kind
        radioJob?.cancel()
        if (kind == RadioKind.SAVED) {
            radio = Page(stations)
            return
        }
        if (kind == RadioKind.SEARCH && query.isBlank()) return
        val path = when (kind) {
            RadioKind.PERSIAN -> "/json/stations/search?language=persian&hidebroken=true&order=clickcount&reverse=true&limit=60"
            RadioKind.SEARCH -> "/json/stations/search?name=${query.trim().encoded()}&hidebroken=true&order=clickcount&reverse=true&limit=60"
            else -> "/json/stations/topclick/60?hidebroken=true"
        }
        radio = Page(busy = true)
        radioJob = viewModelScope.launch {
            radio = fetch { parseStations(firstWorking(RADIO_HOSTS.map { it + path })) }
        }
    }

    fun isSaved(station: OnlineTrack) = stations.any { it.id == station.id }

    fun toggleStation(station: OnlineTrack) {
        stations = if (isSaved(station)) stations.filterNot { it.id == station.id } else stations + station
        store.saveStations(stations)
        if (radioKind == RadioKind.SAVED) radio = Page(stations)
    }

    // ---- free music
    fun saveJamendoKey(key: String) {
        store.jamendoKey = key
        jamendoKey = key.trim()
        music = Page()
        if (jamendoKey.isNotEmpty()) loadMusic("")
    }

    fun loadMusic(query: String) {
        if (jamendoKey.isEmpty()) return
        musicJob?.cancel()
        music = Page(busy = true)
        val search = if (query.isBlank()) "&order=popularity_week" else "&search=${query.trim().encoded()}"
        val address = "https://api.jamendo.com/v3.0/tracks/?client_id=${jamendoKey.encoded()}&format=json&limit=50&audioformat=mp32&imagesize=300$search"
        musicJob = viewModelScope.launch { music = fetch { parseJamendo(Http.get(address)) } }
    }

    // ---- podcasts
    fun searchPodcasts(query: String) {
        if (query.isBlank()) return
        podcastJob?.cancel()
        podcastResults = Page(busy = true)
        val address = "https://itunes.apple.com/search?media=podcast&limit=25&term=${query.trim().encoded()}"
        podcastJob = viewModelScope.launch { podcastResults = fetch { parsePodcastSearch(Http.get(address)) } }
    }

    fun isSubscribed(podcast: PodcastInfo) = podcasts.any { it.feedUrl == podcast.feedUrl }

    fun toggleSubscription(podcast: PodcastInfo) {
        podcasts = if (isSubscribed(podcast)) podcasts.filterNot { it.feedUrl == podcast.feedUrl } else podcasts + podcast
        store.savePodcasts(podcasts)
    }

    fun open(podcast: PodcastInfo) {
        openPodcast = podcast
        episodes = Page(busy = true)
        episodeJob?.cancel()
        episodeJob = viewModelScope.launch {
            episodes = fetch { readFeed(podcast.feedUrl).episodes }
        }
    }

    fun closePodcast() {
        episodeJob?.cancel()
        openPodcast = null
    }

    /** Opens a feed from its address, e.g. one pasted by the listener. */
    fun openFeed(address: String) {
        if (!isWebAddress(address)) {
            podcastResults = Page(failed = true)
            return
        }
        podcastResults = Page(busy = true)
        podcastJob?.cancel()
        podcastJob = viewModelScope.launch {
            val result = fetch { listOf(readFeed(address.trim())) }
            val feed = result.items.firstOrNull()
            if (feed == null) {
                podcastResults = Page(failed = true, message = result.message)
            } else {
                podcastResults = Page()
                val info = PodcastInfo(feed.title.ifEmpty { titleFromUrl(address) }, "", address.trim(), feed.image)
                if (!isSubscribed(info)) toggleSubscription(info)
                openPodcast = info
                episodes = Page(feed.episodes)
            }
        }
    }

    private suspend fun readFeed(address: String): Feed = withContext(Dispatchers.Default) {
        val text = Http.get(address)
        val parser = Xml.newPullParser().apply { setInput(StringReader(text)) }
        parseFeed(parser)
    }

    private suspend fun <T> fetch(load: suspend () -> List<T>): Page<T> = try {
        Page(withContext(Dispatchers.IO) { load() })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Page(failed = true, message = e.message)
    }

    private fun firstWorking(addresses: List<String>): String {
        var last: Exception? = null
        for (address in addresses) {
            try {
                return Http.get(address)
            } catch (e: Exception) {
                last = e
            }
        }
        throw last ?: IllegalStateException()
    }

    // ---- link
    fun playLink(address: String) {
        val value = address.trim()
        if (!isWebAddress(value)) {
            linkFailed = true
            return
        }
        linkFailed = false
        linkBusy = true
        viewModelScope.launch {
            val target = if (isPlaylistFile(value)) {
                runCatching { withContext(Dispatchers.IO) { firstStreamUrl(Http.get(value)) } }.getOrNull()
            } else {
                value
            }
            linkBusy = false
            if (target == null) {
                linkFailed = true
            } else {
                player.playOnline(listOf(onlineTrack(target, titleFromUrl(target))), 0)
            }
        }
    }

    fun linkEdited() {
        linkFailed = false
    }

    private fun String.encoded() = URLEncoder.encode(this, "UTF-8")
}
