package ro.lumenvideostudio.app

import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView

@Composable
fun LumenVideoPreview(
    videoUri: String?,
    trimStartMs: Long = 0L,
    trimEndMs: Long = 0L
) {
    val context = LocalContext.current
    if (videoUri == null) {
        Box(Modifier.fillMaxSize())
        return
    }

    val player = remember(videoUri, trimStartMs, trimEndMs) {
        ExoPlayer.Builder(context).build().apply {
            val clipping = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(trimStartMs.coerceAtLeast(0L))
                .apply {
                    if (trimEndMs > trimStartMs) setEndPositionMs(trimEndMs)
                }
                .build()
            val item = MediaItem.Builder()
                .setUri(Uri.parse(videoUri))
                .setClippingConfiguration(clipping)
                .build()
            setMediaItem(item)
            prepare()
            playWhenReady = false
        }
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { viewContext ->
            PlayerView(viewContext).apply {
                this.player = player
                useController = true
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_FIT
            }
        },
        update = { it.player = player }
    )
}
