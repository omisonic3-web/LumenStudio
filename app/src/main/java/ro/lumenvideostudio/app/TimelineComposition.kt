package ro.lumenvideostudio.app

import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.Effects
import androidx.media3.effect.ScaleAndRotateTransformation
import androidx.media3.effect.Brightness
import androidx.media3.effect.Contrast

data class TimelineCompositionClip(
    val uri: String,
    val mediaType: String,
    val durationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val rotationDegrees: Int = 0,
    val brightness: Float = 0f,
    val contrast: Float = 0f
)

@OptIn(UnstableApi::class)
fun buildTimelineComposition(
    clips: List<TimelineCompositionClip>,
    requireKnownDurations: Boolean = false
): Composition? {
    val visualItems = clips.filter {
        (it.mediaType == "VIDEO" || it.mediaType == "IMAGE") &&
            (!requireKnownDurations || it.durationMs > 0L)
    }.mapNotNull { clip ->
        val selectedDuration = (clip.trimEndMs - clip.trimStartMs).coerceAtLeast(1L)
        val mediaItem = if (clip.mediaType == "IMAGE") {
            MediaItem.Builder()
                .setUri(Uri.parse(clip.uri))
                .setImageDurationMs(selectedDuration)
                .build()
        } else {
            val builder = MediaItem.Builder().setUri(Uri.parse(clip.uri))
            if (clip.durationMs > 0L && clip.trimEndMs > clip.trimStartMs) {
                builder.setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                        .setEndPositionMs(clip.trimEndMs)
                        .build()
                )
            }
            builder.build()
        }
        val editedBuilder = EditedMediaItem.Builder(mediaItem)
        val videoEffects = buildList {
            if (clip.rotationDegrees % 360 != 0) {
                add(ScaleAndRotateTransformation.Builder()
                    .setRotationDegrees(clip.rotationDegrees.toFloat()).build())
            }
            if (clip.brightness != 0f) add(Brightness(clip.brightness.coerceIn(-1f, 1f)))
            if (clip.contrast != 0f) add(Contrast(clip.contrast.coerceIn(-1f, 1f)))
        }
        if (videoEffects.isNotEmpty()) {
            editedBuilder.setEffects(Effects(emptyList(), videoEffects))
        }
        if (clip.mediaType == "IMAGE") {
            editedBuilder.setFrameRate(30)
        } else if (clip.durationMs > 0L) {
            editedBuilder.setDurationUs(clip.durationMs * 1_000L)
        }
        editedBuilder.build()
    }

    if (visualItems.isEmpty()) return null

    val sequences = mutableListOf<EditedMediaItemSequence>()
    sequences += EditedMediaItemSequence.withAudioAndVideoFrom(visualItems)

    val audioItems = clips.filter {
        it.mediaType == "AUDIO" &&
            it.trimEndMs > it.trimStartMs &&
            (!requireKnownDurations || it.durationMs > 0L)
    }.map { clip ->
        val mediaItemBuilder = MediaItem.Builder().setUri(Uri.parse(clip.uri))
        if (clip.durationMs > 0L) {
            mediaItemBuilder.setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.trimStartMs.coerceAtLeast(0L))
                    .setEndPositionMs(clip.trimEndMs)
                    .build()
            )
        }
        val editedBuilder = EditedMediaItem.Builder(mediaItemBuilder.build())
        if (clip.durationMs > 0L) {
            editedBuilder.setDurationUs(clip.durationMs * 1_000L)
        }
        editedBuilder.build()
    }
    if (audioItems.isNotEmpty()) {
        sequences += EditedMediaItemSequence.withAudioFrom(audioItems)
    }

    return Composition.Builder(sequences).build()
}
