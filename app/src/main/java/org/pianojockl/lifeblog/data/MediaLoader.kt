package org.pianojockl.lifeblog.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/** Downloads media through the authenticated API and caches decoded bitmaps. */
class MediaLoader(
    private val cache: CacheStore,
    private val settings: SettingsRepository,
) {
    private val memory = object : LruCache<String, Bitmap>(
        (Runtime.getRuntime().maxMemory() / 8).toInt().coerceAtLeast(8 * 1024 * 1024)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
    }

    private fun decodePreview(bytes: ByteArray, maxDim: Int = 1600): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        var sample = 1
        var w = bounds.outWidth
        var h = bounds.outHeight
        while (w > 0 && h > 0 && (w / sample > maxDim || h / sample > maxDim)) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, opts)
    }

    suspend fun loadImage(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        memory.get(path)?.let { return it.asImageBitmap() }
        val bytes = fetchBytes(path) ?: return null
        val bmp = withContext(Dispatchers.Default) {
            decodePreview(bytes)
        } ?: return null
        memory.put(path, bmp)
        return bmp.asImageBitmap()
    }

    /** URL and auth headers for streaming/playing media directly. */
    suspend fun request(path: String): MediaRequest {
        val settingsNow = settings.current()
        val headers = if (settingsNow.token.isNotBlank()) {
            mapOf("Authorization" to "Bearer ${settingsNow.token}")
        } else emptyMap()
        return MediaRequest(
            url = LifeblogApi(settingsNow.serverUrl, settingsNow.token, null).mediaUrl(path),
            headers = headers,
        )
    }

    /** Streams a media file to [target] without holding it in memory or the cache. */
    suspend fun downloadToFile(path: String, target: File): Boolean = withContext(Dispatchers.IO) {
        val req = request(path)
        val conn = (URL(req.url).openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 60_000
            req.headers.forEach { (k, v) -> setRequestProperty(k, v) }
        }
        try {
            val code = conn.responseCode
            if (code !in 200..299) return@withContext false
            target.parentFile?.mkdirs()
            conn.inputStream.use { input ->
                target.outputStream().use { out -> input.copyTo(out) }
            }
            true
        } catch (e: Exception) {
            runCatching { target.delete() }
            false
        } finally {
            conn.disconnect()
        }
    }

    suspend fun fetchBytes(path: String): ByteArray? {
        val key = "media_" + path.hashCode().toString()
        cache.readBytes(key)?.let { return it }
        return try {
            val settingsNow = settings.current()
            val bytes = withContext(Dispatchers.IO) {
                LifeblogApi(settingsNow.serverUrl, settingsNow.token, null).fetchMediaBytes(path)
            }
            cache.writeBytes(key, bytes)
            bytes
        } catch (e: Exception) {
            null
        }
    }
}
