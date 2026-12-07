package com.amusic.core.design

import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Covers the listener picked from the gallery, one per album, kept in the app's own storage.
 * The music files are never changed. Every cover shown in the app goes through [load], so a
 * picked cover appears everywhere; the system's notification still shows the original.
 */
object CustomCovers {
    /** Changes whenever a cover is set or removed, so shown covers reload. */
    var version by mutableIntStateOf(0)
        private set

    private const val MAX_SIDE = 1024

    private fun file(context: Context, albumId: Long) =
        File(File(context.filesDir, "covers"), "$albumId.jpg")

    fun has(context: Context, albumId: Long) = file(context, albumId).exists()

    internal fun albumOf(uri: Uri): Long? = runCatching { ContentUris.parseId(uri) }.getOrNull()

    internal fun read(context: Context, uri: Uri): Bitmap? {
        val own = file(context, albumOf(uri) ?: return null)
        return if (own.exists()) runCatching { BitmapFactory.decodeFile(own.path) }.getOrNull() else null
    }

    /** Stores the picture at [source] as the cover of [albumId]; false if it cannot be read. */
    suspend fun set(context: Context, albumId: Long, source: Uri): Boolean = withContext(Dispatchers.IO) {
        val ok = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = context.contentResolver.openInputStream(source)
                ?.use { BitmapFactory.decodeStream(it, null, options) } ?: return@runCatching false
            val target = file(context, albumId).apply { parentFile?.mkdirs() }
            val temporary = File(target.path + ".tmp")
            temporary.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 92, it) }
            temporary.renameTo(target)
        }.getOrDefault(false)
        if (ok) changed()
        ok
    }

    suspend fun remove(context: Context, albumId: Long) = withContext(Dispatchers.IO) {
        file(context, albumId).delete()
        changed()
    }

    private suspend fun changed() = withContext(Dispatchers.Main) {
        clearCache()
        version++
    }
}
