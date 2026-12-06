@file:androidx.annotation.OptIn(UnstableApi::class)

package com.amusic.features.video

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import androidx.media3.common.Effect
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.BitmapOverlay
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.TextureOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Transformer
import com.amusic.core.common.VideoClip
import com.amusic.core.common.VideoFormat
import java.io.File
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

private const val FRAME_RATE = 24

/**
 * Encodes an MP4 on this device: the song's own sound with frames from [FrameRenderer].
 * Cancelling the caller stops the work and removes the unfinished file.
 */
object VideoExporter {
    suspend fun export(
        context: Context,
        song: Uri,
        clip: VideoClip,
        format: VideoFormat,
        renderer: () -> FrameRenderer,
        onProgress: (Int) -> Unit = {},
    ): File {
        val folder = File(context.cacheDir, "video").apply { mkdirs() }
        val output = File(folder, "export.mp4")
        val still = File(folder, "frame.png")
        withContext(Dispatchers.IO) {
            output.delete()
            // The picture track is made from one blank image; each frame is drawn over it.
            val blank = Bitmap.createBitmap(format.width, format.height, Bitmap.Config.ARGB_8888)
            blank.eraseColor(android.graphics.Color.BLACK)
            still.outputStream().use { blank.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
        val frames = withContext(Dispatchers.Default) { renderer() }
        var finished = false
        try {
            // Transformer has to be driven from one thread with a looper.
            withContext(Dispatchers.Main) {
                run(context, composition(song, still, clip, format, frames), output, onProgress)
            }
            finished = true
            return output
        } finally {
            still.delete()
            if (!finished) output.delete()
        }
    }

    private fun composition(
        song: Uri,
        still: File,
        clip: VideoClip,
        format: VideoFormat,
        frames: FrameRenderer,
    ): Composition {
        val overlay = object : BitmapOverlay() {
            override fun getBitmap(presentationTimeUs: Long): Bitmap {
                val ms = presentationTimeUs / 1_000
                return frames.render(clip.startMs + ms, ms / 1_000f)
            }
        }
        val effects = listOf<Effect>(
            Presentation.createForWidthAndHeight(format.width, format.height, Presentation.LAYOUT_SCALE_TO_FIT),
            OverlayEffect(listOf<TextureOverlay>(overlay)),
        )
        val picture = EditedMediaItem.Builder(
            MediaItem.Builder().setUri(Uri.fromFile(still)).setImageDurationMs(clip.lengthMs).build(),
        )
            .setDurationUs(clip.lengthMs * 1_000)
            .setFrameRate(FRAME_RATE)
            .setEffects(Effects(emptyList(), effects))
            .build()
        val sound = EditedMediaItem.Builder(
            MediaItem.Builder()
                .setUri(song)
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.startMs)
                        .setEndPositionMs(clip.endMs)
                        .build(),
                )
                .build(),
        )
            .setRemoveVideo(true)
            .build()
        return Composition.Builder(
            EditedMediaItemSequence.Builder(picture).build(),
            EditedMediaItemSequence.Builder(sound).build(),
        ).build()
    }

    private suspend fun run(
        context: Context,
        composition: Composition,
        output: File,
        onProgress: (Int) -> Unit,
    ) = coroutineScope {
        var transformer: Transformer? = null
        val progress = launch {
            val holder = ProgressHolder()
            while (isActive) {
                delay(500)
                if (transformer?.getProgress(holder) == Transformer.PROGRESS_STATE_AVAILABLE) {
                    onProgress(holder.progress)
                }
            }
        }
        try {
            suspendCancellableCoroutine { continuation ->
                val built = Transformer.Builder(context)
                    .setVideoMimeType(MimeTypes.VIDEO_H264)
                    .setAudioMimeType(MimeTypes.AUDIO_AAC)
                    .addListener(object : Transformer.Listener {
                        override fun onCompleted(composition: Composition, exportResult: ExportResult) {
                            continuation.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException,
                        ) {
                            continuation.resumeWithException(exportException)
                        }
                    })
                    .build()
                transformer = built
                // Runs on the main thread, as the caller's dispatcher is Main.
                continuation.invokeOnCancellation { built.cancel() }
                built.start(composition, output.path)
            }
        } finally {
            progress.cancel()
        }
    }
}
