package org.pianojockl.lifeblog.data

import android.content.Context
import java.io.File

/** Tiny JSON file cache for offline viewing of the last loaded timeline/contacts. */
class CacheStore(context: Context) {
    private val dir: File = File(context.filesDir, "api_cache").apply { mkdirs() }

    private fun fileFor(key: String): File {
        val safe = key.replace(Regex("[^A-Za-z0-9_.-]"), "_").take(120)
        return File(dir, "$safe.json")
    }

    fun read(key: String): String? = runCatching {
        fileFor(key).takeIf { it.isFile }?.readText(Charsets.UTF_8)
    }.getOrNull()

    fun write(key: String, value: String) {
        runCatching { fileFor(key).writeText(value, Charsets.UTF_8) }
    }

    private fun bytesFileFor(key: String): File {
        val safe = key.replace(Regex("[^A-Za-z0-9_.-]"), "_").take(120)
        return File(dir, "bin_$safe")
    }

    fun readBytes(key: String): ByteArray? = runCatching {
        bytesFileFor(key).takeIf { it.isFile }?.readBytes()
    }.getOrNull()

    fun writeBytes(key: String, value: ByteArray) {
        runCatching { bytesFileFor(key).writeBytes(value) }
    }
}
