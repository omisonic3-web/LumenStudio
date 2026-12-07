package ro.lumenvideostudio.app

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.transformer.Composition
import androidx.media3.transformer.EditedMediaItem
import androidx.media3.transformer.EditedMediaItemSequence
import androidx.media3.transformer.ExportException
import androidx.media3.transformer.ExportResult
import androidx.media3.transformer.Transformer
import dagger.hilt.android.qualifiers.ApplicationContext
import androidx.core.net.toUri
import java.io.File
import java.io.FileInputStream
import javax.inject.Inject
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import ro.lumenvideostudio.domain.model.VideoClip
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
class VideoExporter @Inject constructor(
    @param:ApplicationContext
    private val context: Context
) {
    suspend fun export(clips: List<VideoClip>, destination: Uri) {
        require(clips.isNotEmpty()) { "Add at least one clip before exporting." }
        val outputFile = File(context.cacheDir, "lumen-export.mp4")
        withContext(Dispatchers.IO) {
            if (outputFile.exists() && !outputFile.delete()) {
                error("A previous export could not be replaced.")
            }
        }

        try {
            withContext(Dispatchers.Main.immediate) {
                render(clips, outputFile)
            }
            withContext(Dispatchers.IO) {
                val output = requireNotNull(
                    context.contentResolver.openOutputStream(destination, "wt")
                ) {
                    "The selected destination could not be opened."
                }
                FileInputStream(outputFile).use { input ->
                    output.use { stream -> input.copyTo(stream) }
                }
            }
        } finally {
            withContext(Dispatchers.IO) { outputFile.delete() }
        }
    }

    private suspend fun render(clips: List<VideoClip>, outputFile: File) =
        suspendCancellableCoroutine { continuation ->
            val editedItems = clips.sortedBy(VideoClip::order).map { clip ->
                val mediaItem = MediaItem.Builder()
                    .setUri(clip.sourceUri.toUri())
                    .setClippingConfiguration(
                        MediaItem.ClippingConfiguration.Builder()
                            .setStartPositionMs(clip.trimStartMs)
                            .setEndPositionMs(clip.trimEndMs)
                            .build()
                    )
                    .build()
                EditedMediaItem.Builder(mediaItem).build()
            }
            val sequence = EditedMediaItemSequence.withAudioAndVideoFrom(editedItems)
            val composition = Composition.Builder(sequence).build()
            val transformer = Transformer.Builder(context)
                .addListener(
                    object : Transformer.Listener {
                        override fun onCompleted(
                            composition: Composition,
                            exportResult: ExportResult
                        ) {
                            if (continuation.isActive) continuation.resume(Unit)
                        }

                        override fun onError(
                            composition: Composition,
                            exportResult: ExportResult,
                            exportException: ExportException
                        ) {
                            if (continuation.isActive) {
                                continuation.resumeWithException(exportException)
                            }
                        }
                    }
                )
                .build()

            continuation.invokeOnCancellation { transformer.cancel() }
            transformer.start(composition, outputFile.absolutePath)
        }
}
