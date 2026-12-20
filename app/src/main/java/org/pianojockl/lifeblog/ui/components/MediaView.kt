package org.pianojockl.lifeblog.ui.components

import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.delay
import org.pianojockl.lifeblog.LifeblogApp
import org.pianojockl.lifeblog.data.MediaRequest

/** Inline video player streaming from the authenticated server. */
@Composable
fun InlineVideoPlayer(path: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = (context.applicationContext as LifeblogApp).container
    var request by remember(path) { mutableStateOf<MediaRequest?>(null) }
    var error by remember(path) { mutableStateOf<String?>(null) }
    var videoView by remember(path) { mutableStateOf<VideoView?>(null) }

    LaunchedEffect(path) {
        request = runCatching { container.media.request(path) }.getOrNull()
        if (request == null) error = "Medium nicht verfügbar"
    }
    DisposableEffect(path) {
        onDispose {
            runCatching { videoView?.stopPlayback() }
            videoView = null
        }
    }

    val req = request
    if (req == null) {
        Box(
            modifier = modifier.background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center,
        ) {
            CircularProgressIndicator(modifier = Modifier.size(28.dp), strokeWidth = 2.dp)
        }
    } else {
        Box(
            modifier = modifier.background(Color.Black),
            contentAlignment = Alignment.Center,
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { ctx ->
                    VideoView(ctx).apply {
                        val controller = MediaController(ctx)
                        controller.setAnchorView(this)
                        setMediaController(controller)
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            controller.show(0)
                        }
                        setOnErrorListener { _, what, extra ->
                            error = "Video kann nicht abgespielt werden ($what/$extra)"
                            true
                        }
                        setVideoURI(Uri.parse(req.url), req.headers)
                        videoView = this
                    }
                },
            )
            if (error != null) {
                Text(
                    error ?: "",
                    color = Color.White,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(8.dp),
                )
            }
        }
    }
}

/** Inline audio player with play/pause and seek bar. */
@Composable
fun InlineAudioPlayer(path: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val container = (context.applicationContext as LifeblogApp).container
    var prepared by remember(path) { mutableStateOf(false) }
    var playing by remember(path) { mutableStateOf(false) }
    var error by remember(path) { mutableStateOf<String?>(null) }
    var durationMs by remember(path) { mutableIntStateOf(0) }
    var positionMs by remember(path) { mutableIntStateOf(0) }
    var scrubbing by remember(path) { mutableStateOf(false) }
    var player by remember(path) { mutableStateOf<MediaPlayer?>(null) }

    LaunchedEffect(path) {
        val req = runCatching { container.media.request(path) }.getOrNull()
        if (req == null) {
            error = "Medium nicht verfügbar"
            return@LaunchedEffect
        }
        val mp = MediaPlayer()
        player = mp
        try {
            mp.setAudioStreamType(AudioManager.STREAM_MUSIC)
            mp.setDataSource(context, Uri.parse(req.url), req.headers)
            mp.setOnPreparedListener { p ->
                prepared = true
                durationMs = runCatching { p.duration }.getOrDefault(0).coerceAtLeast(0)
            }
            mp.setOnCompletionListener {
                playing = false
                positionMs = durationMs
            }
            mp.setOnErrorListener { _, what, extra ->
                error = "Audio kann nicht abgespielt werden ($what/$extra)"
                prepared = false
                playing = false
                true
            }
            mp.prepareAsync()
        } catch (e: Exception) {
            error = e.message ?: "Audio kann nicht abgespielt werden"
        }
    }
    DisposableEffect(path) {
        onDispose {
            runCatching { player?.stop() }
            runCatching { player?.release() }
            player = null
        }
    }
    LaunchedEffect(player, prepared, scrubbing) {
        if (!prepared) return@LaunchedEffect
        while (true) {
            val p = player ?: break
            if (!scrubbing) {
                runCatching { p.currentPosition }.getOrNull()?.let { positionMs = it }
                runCatching { p.duration }.getOrNull()?.let { if (it > 0) durationMs = it }
                playing = runCatching { p.isPlaying }.getOrDefault(false)
            }
            delay(300)
        }
    }

    Column(modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = {
                val p = player ?: return@IconButton
                if (!prepared || error != null) return@IconButton
                runCatching {
                    if (p.isPlaying) {
                        p.pause()
                        playing = false
                    } else {
                        p.start()
                        playing = true
                    }
                }.onFailure { error = it.message ?: "Wiedergabe fehlgeschlagen" }
            }) {
                Icon(
                    if (playing) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = if (playing) "Pause" else "Abspielen",
                )
            }
            Slider(
                value = positionMs.toFloat().coerceIn(0f, maxOf(1, durationMs).toFloat()),
                onValueChange = { value ->
                    scrubbing = true
                    positionMs = value.toInt()
                },
                onValueChangeFinished = {
                    scrubbing = false
                    runCatching { player?.seekTo(positionMs) }
                },
                valueRange = 0f..maxOf(1, durationMs).toFloat(),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                "${formatMs(positionMs)} / ${formatMs(durationMs)}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        when {
            error != null -> Text(
                "Fehler: $error",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.labelSmall,
            )
            !prepared -> Text(
                "Audio wird geladen…",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private fun formatMs(ms: Int): String {
    val total = ms.coerceAtLeast(0) / 1000
    val minutes = total / 60
    val seconds = total % 60
    return "%d:%02d".format(minutes, seconds)
}
