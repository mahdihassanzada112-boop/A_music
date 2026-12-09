package com.amusic.core.audio

import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import com.amusic.core.common.OnlineTrack

@OptIn(UnstableApi::class)
fun OnlineTrack.toMediaItem(): MediaItem {
    val uri = Uri.parse(url)
    return MediaItem.Builder()
        .setMediaId(id.toString())
        .setUri(uri)
        .setRequestMetadata(MediaItem.RequestMetadata.Builder().setMediaUri(uri).build())
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist.ifEmpty { null })
                .setArtworkUri(artworkUrl?.let(Uri::parse))
                .apply { if (durationMs > 0) setDurationMs(durationMs) }
                .build(),
        )
        .build()
}
