package org.pianojockl.lifeblog.data

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Downloads media through the authenticated API and caches decoded bitmaps. */
class MediaLoader(
    private val cache: CacheStore,
    private val settings: SettingsRepository,
) {
    private val memory = LruCache<String, Bitmap>(64)

    suspend fun loadImage(path: String?): ImageBitmap? {
        if (path.isNullOrBlank()) return null
        memory.get(path)?.let { return it.asImageBitmap() }
        val bytes = fetchBytes(path) ?: return null
        val bmp = withContext(Dispatchers.Default) {
            BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
        } ?: return null
        memory.put(path, bmp)
        return bmp.asImageBitmap()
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
