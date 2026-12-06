package com.amusic.features.video

import android.content.ContentValues
import android.content.Context
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/** Puts a finished video into the gallery, under Movies/A-Music. */
object VideoSaver {
    suspend fun save(context: Context, video: File, title: String): Uri = withContext(Dispatchers.IO) {
        val name = fileName(title, System.currentTimeMillis())
        if (Build.VERSION.SDK_INT >= 29) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, name)
                put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
                put(MediaStore.Video.Media.RELATIVE_PATH, Environment.DIRECTORY_MOVIES + "/A-Music")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
                ?: throw IOException("The gallery refused the video")
            try {
                (resolver.openOutputStream(uri) ?: throw IOException("Cannot write the video")).use { out ->
                    video.inputStream().use { it.copyTo(out) }
                }
            } catch (e: IOException) {
                resolver.delete(uri, null, null)
                throw e
            }
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            uri
        } else {
            @Suppress("DEPRECATION")
            val movies = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES)
            val folder = File(movies, "A-Music").apply { mkdirs() }
            val target = video.copyTo(File(folder, name), overwrite = true)
            suspendCancellableCoroutine { continuation ->
                MediaScannerConnection.scanFile(context, arrayOf(target.path), arrayOf("video/mp4")) { _, uri ->
                    if (uri != null) continuation.resume(uri)
                    else continuation.resumeWithException(IOException("The gallery did not list the video"))
                }
            }
        }
    }

    private fun fileName(title: String, time: Long): String {
        val safe = title.filter { it.isLetterOrDigit() || it in " -_" }.trim().take(40)
        return "${safe.ifEmpty { "A-Music" }} $time.mp4"
    }
}
