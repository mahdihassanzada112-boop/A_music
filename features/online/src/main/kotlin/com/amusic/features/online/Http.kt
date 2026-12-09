package com.amusic.features.online

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

internal object Http {
    private const val MAX_BYTES = 6_000_000
    private const val MAX_REDIRECTS = 5

    /** The body of [address] as text. Follows redirects, also from http to https. */
    fun get(address: String): String {
        var url = URL(address)
        repeat(MAX_REDIRECTS + 1) {
            val connection = url.openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = 10_000
                connection.readTimeout = 15_000
                connection.instanceFollowRedirects = false
                connection.setRequestProperty("User-Agent", "A-Music/0.9")
                val code = connection.responseCode
                if (code in 300..399) {
                    val next = connection.getHeaderField("Location") ?: throw IOException("Redirect without address")
                    url = URL(url, next)
                    return@repeat
                }
                if (code !in 200..299) throw IOException("HTTP $code")
                val body = ByteArrayOutputStream()
                connection.inputStream.use { input ->
                    val buffer = ByteArray(8_192)
                    while (body.size() < MAX_BYTES) {
                        val read = input.read(buffer)
                        if (read < 0) break
                        body.write(buffer, 0, read)
                    }
                }
                return body.toString(Charsets.UTF_8.name())
            } finally {
                connection.disconnect()
            }
        }
        throw IOException("Too many redirects")
    }
}
