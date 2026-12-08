package ro.lumenvideostudio.app

import android.content.Context
import android.net.Uri
import android.opengl.Matrix
import android.text.SpannableString
import androidx.media3.common.C
import androidx.media3.common.audio.AudioProcessor
import androidx.media3.common.audio.BaseAudioProcessor
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.OverlayEffect
import androidx.media3.effect.Presentation
import androidx.media3.effect.RgbFilter
import androidx.media3.effect.RgbMatrix
import androidx.media3.effect.StaticOverlaySettings
import androidx.media3.effect.TextOverlay
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ProgressHolder
import androidx.media3.transformer.Effects
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.core.net.toUri
import java.io.File
import java.io.FileInputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import ro.lumenvideostudio.domain.model.VideoClip
import ro.lumenvideostudio.domain.model.ClipMediaType
import ro.lumenvideostudio.domain.model.VideoProject
import ro.lumenvideostudio.domain.model.ColorFilter
import ro.lumenvideostudio.domain.model.TransitionType
import ro.lumenvideostudio.domain.model.ExportProfile
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import androidx.media3.common.Effect

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class VideoExporter @Inject constructor(
    @param:ApplicationContext
    private val context: Context
) {
    private val _progress = MutableStateFlow<Int?>(null)
    val progress: StateFlow<Int?> = _progress.asStateFlow()
    @Volatile
    private var activeTransformer: Transformer? = null

    fun cancel() {
        activeTransformer?.cancel()
    }

    suspend fun export(project: VideoProject, destination: Uri) {
        val clips = project.clips
        require(clips.isNotEmpty()) { "Add at least one clip before exporting." }
        _progress.value = 0
        val outputFile = File(context.cacheDir, "lumen-export.mp4")
        withContext(Dispatchers.IO) {
            if (outputFile.exists() && !outputFile.delete()) {
                error("A previous export could not be replaced.")
            }
        }

        try {
            withContext(Dispatchers.Main.immediate) {
                _progress.value = 25
                render(project, outputFile)
            }
            withContext(Dispatchers.IO) {
                _progress.value = 75
                val output = requireNotNull(
                    context.contentResolver.openOutputStream(destination, "wt")
                ) {
                    "The selected destination could not be opened."
                }
                FileInputStream(outputFile).use { input ->
                    output.use { stream -> input.copyTo(stream) }
                }
                _progress.value = 100
            }
        } finally {
            activeTransformer = null
            _progress.value = null
            withContext(Dispatchers.IO) { outputFile.delete() }
        }
    }

    private suspend fun render(project: VideoProject, outputFile: File) =
        suspendCancellableCoroutine { continuation ->
            val clips = project.clips.sortedBy(VideoClip::order)
            var clipTimelineStartMs = 0L
            val editedItems = clips.map { clip ->
                val currentClipStartMs = clipTimelineStartMs
                val currentClipEndMs = currentClipStartMs + clip.trimmedDurationMs
                clipTimelineStartMs = currentClipEndMs
                val mediaItemBuilder = MediaItem.Builder()
                    .setUri(clip.sourceUri.toUri())
                if (clip.mediaType == ClipMediaType.IMAGE) {
                    mediaItemBuilder.setImageDurationMs(clip.trimmedDurationMs)
                } else {
                    mediaItemBuilder.setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.trimStartMs)
                            .setEndPositionMs(clip.trimEndMs)
                            .build()
                    )
                }
                val mediaItem = mediaItemBuilder.build()
                val videoEffects = mutableListOf<Effect>()
                when (clip.colorFilter) {
                    ColorFilter.GRAYSCALE -> videoEffects += RgbFilter.createGrayscaleFilter()
                    ColorFilter.INVERT -> videoEffects += RgbFilter.createInvertedFilter()
                    ColorFilter.BRIGHT -> videoEffects += KeyframeBrightnessMatrix(
                        clip.trimmedDurationMs,
                        clip.brightnessStart,
                        clip.brightnessEnd
                    )
                    ColorFilter.NORMAL -> Unit
                }
                if (clip.transitionType == TransitionType.FADE && clip.transitionDurationMs > 0L) {
                    videoEffects += KeyframeFadeMatrix(
                        clip.trimmedDurationMs,
                        clip.transitionDurationMs
                    )
                }
                // Overlay times are stored on the full project timeline, while each
                // EditedMediaItem receives timestamps relative to its own trimmed clip.
                val textOverlays = project.overlays
                    .filter { overlay ->
                        overlay.endMs > currentClipStartMs &&
                            overlay.startMs < currentClipEndMs
                    }
                    .map { overlay ->
                        val localStartMs = (overlay.startMs - currentClipStartMs)
                            .coerceAtLeast(0L)
                        val localEndMs = (overlay.endMs - currentClipStartMs)
                            .coerceAtMost(clip.trimmedDurationMs)
                        val settings = StaticOverlaySettings.Builder()
                            .setBackgroundFrameAnchor(overlay.positionX, overlay.positionY)
                            .setOverlayFrameAnchor(0.5f, 0.5f)
                            .setScale(0.85f, 0.85f)
                            .build()
                        object : TextOverlay() {
                            override fun getText(presentationTimeUs: Long): SpannableString =
                                if (presentationTimeUs in localStartMs * 1000..localEndMs * 1000) {
                                    SpannableString(overlay.text)
                                } else {
                                    SpannableString("")
                                }

                            override fun getOverlaySettings(presentationTimeUs: Long) =
                                settings
                        }
                    }
                if (textOverlays.isNotEmpty()) {
                    videoEffects += OverlayEffect(textOverlays)
                }
                val audioProcessors = if (clip.mediaType == ClipMediaType.IMAGE) {
                    emptyList()
                } else {
                    listOf(
                        FadeVolumeAudioProcessor(
                            volumePercent = clip.volumePercent,
                            fadeInMs = if (clip.transitionType == TransitionType.FADE) clip.transitionDurationMs else 0L,
                            fadeOutMs = if (clip.transitionType == TransitionType.FADE) clip.transitionDurationMs else 0L,
                            durationMs = clip.trimmedDurationMs
                        )
                    )
                }
                val editedItemBuilder = EditedMediaItem.Builder(mediaItem)
                    .setEffects(Effects(audioProcessors, videoEffects))
                if (clip.mediaType == ClipMediaType.IMAGE) {
                    editedItemBuilder.setFrameRate(30)
                }
                editedItemBuilder.build()
            }
            val sequence = EditedMediaItemSequence.withAudioAndVideoFrom(editedItems)
            val sequences = mutableListOf(sequence)

            // Each background track must be its own parallel audio-only sequence.
            // Putting several items in one sequence concatenates them one after another
            // instead of mixing them over the video at the same time.
            project.audioTracks.forEach { track ->
                val mediaItem = MediaItem.Builder()
                    .setUri(track.sourceUri.toUri())
                    .build()
                val audioItem = EditedMediaItem.Builder(mediaItem)
                    .setEffects(
                        Effects(
                            listOf(
                                FadeVolumeAudioProcessor(
                                    volumePercent = track.volumePercent,
                                    fadeInMs = track.fadeInMs,
                                    fadeOutMs = track.fadeOutMs,
                                    durationMs = track.durationMs
                                )
                            ),
                            emptyList()
                        )
                    )
                    .build()
                val audioSequence = EditedMediaItemSequence.withAudioFrom(listOf(audioItem))
                    .buildUpon()
                    .setIsLooping(false)
                    .build()
                sequences += audioSequence
            }
            val compositionBuilder = Composition.Builder(sequences)
            val profileHeight = when (project.exportProfile) {
                ExportProfile.FAST_720P -> 720
                ExportProfile.BALANCED_1080P -> 1080
                ExportProfile.ORIGINAL_RESOLUTION -> null
            }
            if (profileHeight != null) {
                compositionBuilder.setEffects(
                    androidx.media3.transformer.Effects(
                        emptyList(),
                        listOf(Presentation.createForHeight(profileHeight))
                    )
                )
            }
            val composition = compositionBuilder.build()
            var progressJob: Job? = null
            val transformer = Transformer.Builder(context)
                .addListener(
                    object : Transformer.Listener {
                        override fun onCompleted(
                            composition: Composition,
                            exportResult: ExportResult
                        ) {
                            progressJob?.cancel()
                            if (continuation.isActive) continuation.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            progressJob?.cancel()
                            if (continuation.isActive) {
                                continuation.resumeWithException(exportException)
                            }
                        }
                    }
                )
                .build()

            activeTransformer = transformer
            continuation.invokeOnCancellation {
                progressJob?.cancel()
                transformer.cancel()
                _progress.value = null
            }
            transformer.start(composition, outputFile.absolutePath)
            progressJob = CoroutineScope(Dispatchers.Main.immediate).launch {
                val holder = ProgressHolder()
                while (isActive && continuation.isActive) {
                    val state = transformer.getProgress(holder)
                    if (state == Transformer.PROGRESS_STATE_AVAILABLE) {
                        _progress.value = holder.progress.coerceIn(0, 100)
                    }
                    if (state == Transformer.PROGRESS_STATE_NOT_STARTED) break
                    delay(400L)
                }
            }
        }
}

@UnstableApi
internal class KeyframeBrightnessMatrix(
    private val durationMs: Long,
    private val startBrightness: Float,
    private val endBrightness: Float
) : RgbMatrix {
    override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray {
        val matrix = FloatArray(16)
        Matrix.setIdentityM(matrix, 0)
        if (useHdr) return matrix
        val progress = if (durationMs > 0L) {
            (presentationTimeUs / 1000f / durationMs).coerceIn(0f, 1f)
        } else {
            0f
        }
        val brightness = startBrightness + (endBrightness - startBrightness) * progress
        Matrix.translateM(matrix, 0, brightness, brightness, brightness)
        return matrix
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int) = false
}

@UnstableApi
private class KeyframeFadeMatrix(
    private val durationMs: Long,
    private val fadeMs: Long
) : RgbMatrix {
    override fun getMatrix(presentationTimeUs: Long, useHdr: Boolean): FloatArray {
        val identity = FloatArray(16)
        Matrix.setIdentityM(identity, 0)
        if (useHdr) return identity
        val timeMs = presentationTimeUs / 1000L
        val fadeDuration = fadeMs.coerceIn(1L, durationMs.coerceAtLeast(1L))
        val fadeIn = (timeMs.coerceIn(0L, fadeDuration).toFloat() / fadeDuration)
        val fadeOut = ((durationMs - timeMs).coerceIn(0L, fadeDuration).toFloat() / fadeDuration)
        val brightness = ((minOf(fadeIn, fadeOut) - 1f).coerceIn(-1f, 0f))
        Matrix.translateM(identity, 0, brightness, brightness, brightness)
        return identity
    }

    override fun isNoOp(inputWidth: Int, inputHeight: Int) = false
}

@UnstableApi
private class FadeVolumeAudioProcessor(
    private val volumePercent: Int,
    private val fadeInMs: Long,
    private val fadeOutMs: Long,
    private val durationMs: Long
) : BaseAudioProcessor() {
    // Track sample frames rather than adding integer milliseconds per frame.
    // At 44.1/48 kHz, 1_000 / sampleRate truncates to zero and would disable fades.
    private var positionFrames = 0L
    private var sampleRate = 1

    override fun onConfigure(inputAudioFormat: AudioProcessor.AudioFormat): AudioProcessor.AudioFormat {
        if (inputAudioFormat.encoding != C.ENCODING_PCM_16BIT) {
            throw AudioProcessor.UnhandledAudioFormatException(inputAudioFormat)
        }
        sampleRate = inputAudioFormat.sampleRate.coerceAtLeast(1)
        positionFrames = 0L
        return inputAudioFormat
    }

    override fun isActive() =
        super.isActive() && (volumePercent != 100 || fadeInMs > 0L || fadeOutMs > 0L)

    override fun queueInput(input: ByteBuffer) {
        val format = inputAudioFormat
        val frameBytes = format.bytesPerFrame.coerceAtLeast(2)
        val frameCount = input.remaining() / frameBytes
        val output = replaceOutputBuffer(input.remaining()).order(ByteOrder.LITTLE_ENDIAN)
        input.order(ByteOrder.LITTLE_ENDIAN)

        val baseGain = volumePercent.coerceIn(0, 100) / 100f
        repeat(frameCount) {
            val positionMs = positionFrames * 1_000L / sampleRate
            val fadeInGain = if (fadeInMs > 0L) {
                (positionMs.toFloat() / fadeInMs).coerceIn(0f, 1f)
            } else {
                1f
            }
            val remainingMs = (durationMs - positionMs).coerceAtLeast(0L)
            val fadeOutGain = if (fadeOutMs > 0L) {
                (remainingMs.toFloat() / fadeOutMs).coerceIn(0f, 1f)
            } else {
                1f
            }
            val gain = baseGain * minOf(fadeInGain, fadeOutGain)
            repeat(format.channelCount) {
                if (input.remaining() >= 2) {
                    val sample = (input.getShort() * gain).toInt()
                        .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                        .toShort()
                    output.putShort(sample)
                }
            }
            positionFrames++
        }
        if (input.hasRemaining()) input.position(input.limit())
        output.flip()
    }

    override fun onQueueEndOfStream() = Unit

    override fun onFlush() {
        positionFrames = 0L
    }

    override fun onReset() {
        positionFrames = 0L
    }
}
