package app.birthdaycalendar.sync

import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URI
import java.util.concurrent.atomic.AtomicInteger
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

/**
 * Downloads Facebook photos (public, signed CDN links that expire after a few weeks, so they
 * are saved on the phone). A failed download is simply left out; the old photo stays.
 */
suspend fun <K> downloadPhotos(urls: Map<K, String>, onProgress: (done: Int, total: Int) -> Unit): Map<K, ByteArray> {
    val done = AtomicInteger()
    val io = Dispatchers.IO.limitedParallelism(6)
    return coroutineScope {
        urls.map { (id, url) ->
            async(io) {
                val bytes = runCatching { fetchImage(url) }.getOrNull()
                withContext(Dispatchers.Main) { onProgress(done.incrementAndGet(), urls.size) }
                bytes?.let { id to it }
            }
        }.awaitAll().filterNotNull().toMap()
    }
}

/**
 * Photo links come from data inside the Facebook page, so they are only followed to Facebook's own
 * photo servers, over https. Anything else (another site, the home network, a local file) is refused.
 */
fun isFacebookPhotoUrl(url: String): Boolean {
    val uri = runCatching { URI(url) }.getOrNull() ?: return false
    val host = uri.host?.lowercase() ?: return false
    return uri.scheme == "https" && (host == "fbcdn.net" || host.endsWith(".fbcdn.net"))
}

/** Profile photos are a few KB; anything this big is not one. */
private const val MAX_PHOTO_BYTES = 2 * 1024 * 1024

private fun fetchImage(url: String): ByteArray? {
    if (!isFacebookPhotoUrl(url)) return null
    val connection = URI(url).toURL().openConnection() as HttpURLConnection
    connection.connectTimeout = 15_000
    connection.readTimeout = 15_000
    connection.instanceFollowRedirects = false // a redirect could lead off Facebook's photo servers
    return try {
        if (connection.responseCode == 200 && connection.contentType.orEmpty().startsWith("image/")) {
            connection.inputStream.use { input -> readAtMost(input, MAX_PHOTO_BYTES) }
        } else {
            null
        }
    } finally {
        connection.disconnect()
    }
}

private fun readAtMost(input: InputStream, limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    while (true) {
        val n = input.read(buffer)
        if (n < 0) return out.toByteArray()
        if (out.size() + n > limit) throw IOException("Photo larger than $limit bytes")
        out.write(buffer, 0, n)
    }
}
