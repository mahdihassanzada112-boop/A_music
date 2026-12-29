package com.amusic.features.video

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import android.util.Log
import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.amusic.core.audio.PlayerController
import com.amusic.core.common.BackgroundScene
import com.amusic.core.common.ParsedLyrics
import com.amusic.core.common.Song
import com.amusic.core.common.VideoFormat
import com.amusic.core.common.VideoStyle
import com.amusic.core.common.parseLyrics
import com.amusic.core.common.videoClip
import com.amusic.core.common.videoClipBetween
import com.amusic.core.design.BackgroundPhoto
import com.amusic.core.design.CustomCovers
import com.amusic.core.design.loadArtwork
import com.amusic.core.storage.SettingsRepository
import com.amusic.core.theming.OffscreenBackground
import com.amusic.data.LibraryRepository
import com.amusic.data.LyricsRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** What was chosen when the screen opened; a later song change does not affect it. */
class VideoSource(
    val song: Song,
    val cover: Bitmap?,
    /** null when the song has no synced lyrics. */
    val lyrics: ParsedLyrics?,
    val lyricsOffsetMs: Long,
    val scene: BackgroundScene,
    /** The listener's background picture, if one is set. */
    val photo: Bitmap? = null,
)

data class VideoOptions(
    val format: VideoFormat = VideoFormat.PORTRAIT,
    /** null for the whole song. */
    val lengthSeconds: Int? = MANUAL_LENGTH,
    val startMs: Long = 0,
    /** Where a hand-picked part ends; used when [lengthSeconds] is [MANUAL_LENGTH]. */
    val endMs: Long = 30_000,
    val lyrics: Boolean = true,
    val studio: Boolean = true,
    val style: VideoStyle = VideoStyle.PANEL,
    /** Use the background picture, when there is one. */
    val photo: Boolean = true,
) {
    val manual get() = lengthSeconds == MANUAL_LENGTH

    fun clip(durationMs: Long) =
        if (manual) videoClipBetween(durationMs, startMs, endMs)
        else videoClip(durationMs, startMs, lengthSeconds?.let { it * 1_000L })
}

/** Stands for "the start and end are set by hand" among the length choices. */
const val MANUAL_LENGTH = -1

sealed interface ExportState {
    data object Idle : ExportState
    data class Working(val percent: Int) : ExportState
    data class Done(val video: Uri) : ExportState
    data object Failed : ExportState
}

fun VideoSource.renderer(options: VideoOptions, scheme: ColorScheme) = FrameRenderer(
    format = options.format,
    title = song.title,
    artist = song.artist,
    cover = cover,
    lyrics = lyrics?.takeIf { options.lyrics },
    lyricsOffsetMs = lyricsOffsetMs,
    background = if (options.studio) {
        OffscreenBackground(scene, cover, scheme, options.format.width, options.format.height)
    } else {
        null
    },
    accent = scheme.primary.toArgb(),
    photo = photo?.takeIf { options.photo },
    style = options.style,
    songDurationMs = song.durationMs,
)

@HiltViewModel
class VideoViewModel @Inject constructor(
    @param:ApplicationContext private val context: Context,
    private val player: PlayerController,
    private val library: LibraryRepository,
    private val lyricsRepository: LyricsRepository,
    private val settings: SettingsRepository,
) : ViewModel() {
    var source by mutableStateOf<VideoSource?>(null)
        private set
    var noSong by mutableStateOf(false)
        private set
    var options by mutableStateOf(VideoOptions())
        private set
    var export by mutableStateOf<ExportState>(ExportState.Idle)
        private set
    private var job: Job? = null

    /** The album whose cover can be changed here; null for songs from the internet. */
    var albumId by mutableStateOf<Long?>(null)
        private set

    /** Picks up a changed cover or background picture without losing the chosen options. */
    fun reload() {
        if (export is ExportState.Working) return
        val keep = options
        viewModelScope.launch {
            load()
            options = keep
        }
    }

    init {
        viewModelScope.launch { load() }
    }

    private suspend fun load() {
        val id = player.state.value.current?.songId
        val song = id?.let { library.songsByIds(listOf(it)).firstOrNull() }
        if (song == null) {
            noSong = true
            return
        }
        val stored = lyricsRepository.observe(song.id).first()
        val lyrics = stored?.let { parseLyrics(it.content) }?.takeIf { it.synced }
        val cover = player.state.value.artworkUri?.let { loadArtwork(context, it, 720) }
        val position = player.positionMs()
        options = options.copy(startMs = position)
        source = VideoSource(
            song, cover, lyrics, stored?.offsetMs ?: 0, settings.background.first().scene,
            BackgroundPhoto.load(context),
        )
        albumId = player.state.value.artworkUri?.let(CustomCovers::albumOf)
    }

    fun change(changed: VideoOptions) {
        if (export is ExportState.Working) return
        options = changed
        export = ExportState.Idle
    }

    fun make(scheme: ColorScheme) {
        val from = source ?: return
        if (export is ExportState.Working) return
        val chosen = options
        export = ExportState.Working(0)
        job = viewModelScope.launch {
            export = try {
                val file = VideoExporter.export(
                    context,
                    Uri.parse(from.song.contentUri),
                    chosen.clip(from.song.durationMs),
                    chosen.format,
                    renderer = { from.renderer(chosen, scheme) },
                    onProgress = { export = ExportState.Working(it) },
                )
                try {
                    ExportState.Done(VideoSaver.save(context, file, from.song.title))
                } finally {
                    file.delete()
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // Encoders differ between devices; any failure is reported, not fatal.
                Log.e("VideoExport", "Export failed", e)
                ExportState.Failed
            }
        }
    }

    fun cancel() {
        job?.cancel()
        export = ExportState.Idle
    }

    fun permissionRefused() {
        export = ExportState.Failed
    }
}
