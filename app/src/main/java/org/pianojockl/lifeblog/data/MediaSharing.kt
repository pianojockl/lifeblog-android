package org.pianojockl.lifeblog.data

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.pianojockl.lifeblog.AppContainer
import java.io.File

private val MIME_EXTENSIONS = mapOf(
    "image/jpeg" to ".jpg",
    "image/jpg" to ".jpg",
    "image/png" to ".png",
    "image/gif" to ".gif",
    "image/webp" to ".webp",
    "image/heic" to ".heic",
    "image/bmp" to ".bmp",
    "video/mp4" to ".mp4",
    "video/3gpp" to ".3gp",
    "video/webm" to ".webm",
    "video/quicktime" to ".mov",
    "audio/mpeg" to ".mp3",
    "audio/mp4" to ".m4a",
    "audio/ogg" to ".ogg",
    "audio/opus" to ".opus",
    "audio/amr" to ".amr",
    "audio/wav" to ".wav",
    "audio/x-wav" to ".wav",
    "application/pdf" to ".pdf",
    "text/plain" to ".txt",
)

private fun sanitizeFilename(name: String): String =
    name.replace(Regex("[^A-Za-z0-9._-]+"), "_").trim('_').take(80).ifBlank { "medium" }

fun attachmentFilename(att: Attachment): String {
    val provided = att.filename?.takeIf { it.isNotBlank() }?.let { sanitizeFilename(it) }
    val base = provided ?: "${att.kind}_${att.sha256.take(12)}"
    val hasExtension = base.substringAfterLast('.', "").let { it.isNotEmpty() && it.length <= 5 && base.contains('.') }
    val ext = if (hasExtension) "" else {
        MIME_EXTENSIONS[att.mimeType?.lowercase()] ?: ""
    }
    return "${att.sha256.take(8)}_$base$ext"
}

/** Downloads the attachment (if needed) and opens the Android share sheet. */
suspend fun shareAttachment(context: Context, container: AppContainer, att: Attachment): Boolean {
    val url = att.url ?: return false
    val bytes = container.media.fetchBytes(url) ?: return false
    return withContext(Dispatchers.IO) {
        try {
            val dir = File(context.cacheDir, "shared").apply { mkdirs() }
            val cutoff = System.currentTimeMillis() - 24L * 60L * 60L * 1000L
            dir.listFiles()?.forEach { if (it.lastModified() < cutoff) it.delete() }
            val file = File(dir, attachmentFilename(att))
            file.writeBytes(bytes)
            val uri: Uri = FileProvider.getUriForFile(
                context, "${context.packageName}.fileprovider", file,
            )
            val mime = att.mimeType?.takeIf { it.isNotBlank() }
                ?: MimeTypeMap.getSingleton()
                    .getMimeTypeFromExtension(file.extension.lowercase())
                ?: "*/*"
            val send = Intent(Intent.ACTION_SEND).apply {
                type = mime
                putExtra(Intent.EXTRA_STREAM, uri)
                if (!att.caption.isNullOrBlank()) putExtra(Intent.EXTRA_TEXT, att.caption)
                clipData = ClipData.newRawUri(file.name, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(send, "Medium teilen").apply {
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                if (context !is Activity) addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (e: Exception) {
            false
        }
    }
}
