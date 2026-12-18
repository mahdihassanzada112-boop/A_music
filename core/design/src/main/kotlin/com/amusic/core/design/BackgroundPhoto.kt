package com.amusic.core.design

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * One picture from the gallery used as the background of the player and of videos, kept in
 * the app's own storage. It sits under the studio background, which can show it through.
 */
object BackgroundPhoto {
    /** Changes whenever the picture is set or removed. */
    var version by mutableIntStateOf(0)
        private set

    private const val MAX_SIDE = 1600

    private fun file(context: Context) = File(File(context.filesDir, "background"), "photo.jpg")

    fun has(context: Context) = file(context).exists()

    /** The picture, or null when none is set or it cannot be read. */
    suspend fun load(context: Context): Bitmap? = withContext(Dispatchers.IO) {
        val own = file(context)
        if (own.exists()) runCatching { BitmapFactory.decodeFile(own.path) }.getOrNull() else null
    }

    /** Stores the picture at [source]; false if it cannot be read. */
    suspend fun set(context: Context, source: Uri): Boolean = withContext(Dispatchers.IO) {
        val ok = runCatching {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(source)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_SIDE) sample *= 2
            val options = BitmapFactory.Options().apply { inSampleSize = sample }
            val bitmap = context.contentResolver.openInputStream(source)
                ?.use { BitmapFactory.decodeStream(it, null, options) } ?: return@runCatching false
            val target = file(context).apply { parentFile?.mkdirs() }
            val temporary = File(target.path + ".tmp")
            temporary.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            temporary.renameTo(target)
        }.getOrDefault(false)
        if (ok) withContext(Dispatchers.Main) { version++ }
        ok
    }

    suspend fun remove(context: Context) {
        withContext(Dispatchers.IO) { file(context).delete() }
        withContext(Dispatchers.Main) { version++ }
    }
}

/** The background picture, reloaded when it changes; null when there is none. */
@Composable
fun rememberBackgroundPhoto(): ImageBitmap? {
    val context = LocalContext.current
    val photo by produceState<ImageBitmap?>(null, BackgroundPhoto.version) {
        value = BackgroundPhoto.load(context)?.asImageBitmap()
    }
    return photo
}
