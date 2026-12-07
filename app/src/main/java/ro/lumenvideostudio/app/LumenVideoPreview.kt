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
import androidx.media3.common.util.ExperimentalApi
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.transformer.CompositionPlayer
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import ro.lumenvideostudio.design.editor.EditorTimelineClip

@OptIn(UnstableApi::class, ExperimentalApi::class)
@Composable
fun LumenVideoPreview(
    videoUri: String?,
    timelineClips: List<EditorTimelineClip>,
    trimStartMs: Long = 0L,
    trimEndMs: Long = 0L
) {
    val context = LocalContext.current
    val composition = remember(timelineClips) {
        buildTimelineComposition(
            clips = timelineClips.map {
                TimelineCompositionClip(
                    uri = it.uri,
                    mediaType = it.mediaType,
                    durationMs = it.durationMs,
                    trimStartMs = it.trimStartMs,
                    trimEndMs = it.trimEndMs,
                    rotationDegrees = it.rotationDegrees,
                    brightness = it.brightness,
                    contrast = it.contrast,
                    volume = it.volume
                )
            },
            requireKnownDurations = true
        )
    }

    if (composition != null) {
        val player = remember(composition) {
            CompositionPlayer.Builder(context).build().apply {
                setComposition(composition)
                prepare()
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
        return
    }

    if (videoUri == null) {
        Box(Modifier.fillMaxSize())
        return
    }

    val player = remember(videoUri, trimStartMs, trimEndMs) {
        ExoPlayer.Builder(context).build().apply {
            val clippingBuilder = MediaItem.ClippingConfiguration.Builder()
                .setStartPositionMs(trimStartMs.coerceAtLeast(0L))
            if (trimEndMs > trimStartMs) {
                clippingBuilder.setEndPositionMs(trimEndMs)
            }
            val item = MediaItem.Builder()
                .setUri(Uri.parse(videoUri))
                .setClippingConfiguration(clippingBuilder.build())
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
