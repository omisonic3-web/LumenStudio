package ro.lumenvideostudio.app

import androidx.core.net.toUri
import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RangeSlider
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.effect.RgbFilter
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import ro.lumenvideostudio.domain.model.VideoClip
import ro.lumenvideostudio.domain.model.MediaAsset
import ro.lumenvideostudio.domain.model.ClipMediaType
import ro.lumenvideostudio.domain.model.AudioTrack
import ro.lumenvideostudio.domain.model.VideoProject
import ro.lumenvideostudio.domain.model.ColorFilter
import ro.lumenvideostudio.domain.model.ExportProfile
import ro.lumenvideostudio.domain.model.TransitionType

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@Composable
fun LumenEditorScreen(
    project: VideoProject,
    isBusy: Boolean,
    exportProgress: Int?,
    onBack: () -> Unit,
    onImportMedia: () -> Unit,
    onImportAudio: () -> Unit,
    onImportImages: () -> Unit,
    onTrimClip: (VideoClip, Long, Long) -> Unit,
    onMoveClip: (VideoClip, Int) -> Unit,
    onRemoveClip: (VideoClip) -> Unit,
    onUpdateClipEffects: (VideoClip, TransitionType, Long, ColorFilter, Float, Float, Int) -> Unit,
    onAddOverlay: () -> Unit,
    onDeleteOverlay: (String) -> Unit,
    onDeleteAudioTrack: (String) -> Unit,
    onUpdateAudioTrack: (AudioTrack) -> Unit,
    onDeleteMediaAsset: (String) -> Unit,
    onAddImageToTimeline: (MediaAsset) -> Unit,
    onUpdateExportProfile: (String, ExportProfile) -> Unit,
    onCancelExport: () -> Unit,
    onExportProject: (VideoProject) -> Unit
) {
    var selectedClipId by remember(project.id) {
        mutableStateOf(project.clips.firstOrNull()?.id)
    }
    val selectedClip = project.clips.firstOrNull { it.id == selectedClipId }
        ?: project.clips.firstOrNull()
    val context = LocalContext.current
    val player = remember(context) { ExoPlayer.Builder(context).build() }
    var previewPositionMs by remember(project.id) { mutableStateOf(0L) }

    LaunchedEffect(player, selectedClip?.id) {
        previewPositionMs = 0L
        while (true) {
            if (selectedClip?.mediaType == ClipMediaType.VIDEO) {
                previewPositionMs = player.currentPosition.coerceAtLeast(0L)
            }
            delay(100L)
        }
    }

    val selectedClipTimelineStartMs = selectedClip?.let { clip ->
        project.clips
            .filter { it.order < clip.order }
            .sumOf { it.trimmedDurationMs }
    } ?: 0L
    val currentProjectPositionMs = selectedClipTimelineStartMs + previewPositionMs
    val activeOverlay = project.overlays.firstOrNull { overlay ->
        currentProjectPositionMs in overlay.startMs..overlay.endMs
    }

    DisposableEffect(player) {
        onDispose { player.release() }
    }
    LaunchedEffect(
        player,
        selectedClip?.sourceUri,
        selectedClip?.trimStartMs,
        selectedClip?.trimEndMs
    ) {
        val clip = selectedClip
        if (clip == null || clip.mediaType == ClipMediaType.IMAGE) {
            player.stop()
            player.clearMediaItems()
        } else {
            val mediaItem = MediaItem.Builder()
                .setUri(clip.sourceUri.toUri())
                .setClippingConfiguration(
                    MediaItem.ClippingConfiguration.Builder()
                        .setStartPositionMs(clip.trimStartMs)
                        .setEndPositionMs(clip.trimEndMs)
                        .build()
                )
                .build()
            player.setMediaItem(mediaItem)
            player.prepare()
        }
    }

    LaunchedEffect(
        player,
        selectedClip?.mediaType,
        selectedClip?.colorFilter,
        selectedClip?.brightnessStart,
        selectedClip?.brightnessEnd,
        selectedClip?.volumePercent,
        selectedClip?.trimmedDurationMs
    ) {
        val clip = selectedClip
        if (clip != null && clip.mediaType == ClipMediaType.VIDEO) {
            val previewEffects = when (clip.colorFilter) {
                ColorFilter.GRAYSCALE -> listOf(RgbFilter.createGrayscaleFilter())
                ColorFilter.INVERT -> listOf(RgbFilter.createInvertedFilter())
                ColorFilter.BRIGHT -> listOf(
                    KeyframeBrightnessMatrix(
                        clip.trimmedDurationMs,
                        clip.brightnessStart,
                        clip.brightnessEnd
                    )
                )
                ColorFilter.NORMAL -> emptyList()
            }
            player.setVideoEffects(previewEffects)
            player.volume = clip.volumePercent / 100f
        } else {
            player.setVideoEffects(emptyList())
            player.volume = 1f
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = onBack) { Text("‹  Proiecte") }
            Spacer(Modifier.weight(1f))
            Text(
                project.name,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
        if (isBusy) {
            LinearProgressIndicator(Modifier.fillMaxWidth())
        }

        if (selectedClip == null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text("Proiectul este pregătit pentru primul clip.")
                    Text(
                        "Alege videoclipuri de pe dispozitiv. Fișierele originale rămân în locul lor.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(onClick = onImportMedia, enabled = !isBusy) {
                        Text("Importă videoclipuri")
                    }
                }
            }
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface)
            ) {
                if (selectedClip.mediaType == ClipMediaType.IMAGE) {
                    MediaAssetThumbnail(
                        sourceUri = selectedClip.sourceUri,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Fit
                    )
                } else {
                    AndroidView(
                        modifier = Modifier.fillMaxSize(),
                        factory = { viewContext ->
                            PlayerView(viewContext).apply {
                                this.player = player
                                useController = true
                            }
                        }
                    )
                }
                activeOverlay?.let { overlay ->
                    Text(
                        text = overlay.text,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(18.dp)
                            .background(
                                Color.Black.copy(alpha = 0.68f),
                                RoundedCornerShape(8.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("MONTĂJ", color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    project.clips.forEach { clip ->
                        FilterChip(
                            selected = clip.id == selectedClip.id,
                            onClick = { selectedClipId = clip.id },
                            label = { Text("${clip.order + 1}. ${clip.displayName}") },
                            enabled = !isBusy
                        )
                    }
                    OutlinedButton(onClick = onImportMedia, enabled = !isBusy) {
                        Text("+ Clip")
                    }
                }
                val selectedIndex = project.clips.indexOfFirst { it.id == selectedClip.id }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { onMoveClip(selectedClip, -1) },
                        enabled = !isBusy && selectedIndex > 0
                    ) {
                        Text("Mută înainte")
                    }
                    OutlinedButton(
                        onClick = { onMoveClip(selectedClip, 1) },
                        enabled = !isBusy && selectedIndex < project.clips.lastIndex
                    ) {
                        Text("Mută după")
                    }
                }
            }

            TrimControls(
                clip = selectedClip,
                isBusy = isBusy,
                onTrimClip = onTrimClip
            )

            AdvancedClipControls(
                clip = selectedClip,
                isBusy = isBusy,
                onUpdateClipEffects = onUpdateClipEffects
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("TEXT ȘI GRAFICĂ", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = onAddOverlay, enabled = !isBusy) { Text("+ Text") }
                    }
                    project.overlays.forEach { overlay ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                overlay.text,
                                modifier = Modifier.weight(1f),
                                maxLines = 1
                            )
                            TextButton(onClick = { onDeleteOverlay(overlay.id) }) { Text("Șterge") }
                        }
                    }
                }
            }

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("PISTĂ AUDIO", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                        letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onImportAudio, enabled = !isBusy) { Text("+ Importă audio") }
                    project.audioTracks.forEach { track ->
                        var volume by remember(track.id, track.volumePercent) {
                            mutableStateOf(track.volumePercent.toFloat())
                        }
                        var fadeIn by remember(track.id, track.fadeInMs) {
                            mutableStateOf(track.fadeInMs.toFloat())
                        }
                        var fadeOut by remember(track.id, track.fadeOutMs) {
                            mutableStateOf(track.fadeOutMs.toFloat())
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(track.displayName, modifier = Modifier.weight(1f), maxLines = 1)
                                TextButton(
                                    onClick = { onDeleteAudioTrack(track.id) },
                                    enabled = !isBusy
                                ) { Text("Șterge") }
                            }
                            Text("Volum: ${volume.toInt()}%", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = volume,
                                onValueChange = { volume = it },
                                onValueChangeFinished = {
                                    onUpdateAudioTrack(
                                        track.copy(
                                            volumePercent = volume.toInt(),
                                            fadeInMs = fadeIn.toLong(),
                                            fadeOutMs = fadeOut.toLong()
                                        )
                                    )
                                },
                                valueRange = 0f..100f,
                                enabled = !isBusy
                            )
                            Text("Fade intrare: ${formatTime(fadeIn.toLong())}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = fadeIn,
                                onValueChange = { fadeIn = it },
                                onValueChangeFinished = {
                                    onUpdateAudioTrack(
                                        track.copy(
                                            volumePercent = volume.toInt(),
                                            fadeInMs = fadeIn.toLong(),
                                            fadeOutMs = fadeOut.toLong()
                                        )
                                    )
                                },
                                valueRange = 0f..5000f,
                                enabled = !isBusy
                            )
                            Text("Fade ieșire: ${formatTime(fadeOut.toLong())}", color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Slider(
                                value = fadeOut,
                                onValueChange = { fadeOut = it },
                                onValueChangeFinished = {
                                    onUpdateAudioTrack(
                                        track.copy(
                                            volumePercent = volume.toInt(),
                                            fadeInMs = fadeIn.toLong(),
                                            fadeOutMs = fadeOut.toLong()
                                        )
                                    )
                                },
                                valueRange = 0f..5000f,
                                enabled = !isBusy
                            )
                        }
                        if (track != project.audioTracks.lastOrNull()) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        }
                    }
                }
            }

            ExportProfileControls(
                project = project,
                isBusy = isBusy,
                onUpdateExportProfile = onUpdateExportProfile
            )

            if (exportProgress != null) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LinearProgressIndicator(
                        progress = { ((exportProgress ?: 0) / 100f).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text("Export în lucru... ${exportProgress}%", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    OutlinedButton(onClick = onCancelExport) { Text("Anulează exportul") }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = { onRemoveClip(selectedClip) },
                    modifier = Modifier.weight(1f),
                    enabled = !isBusy
                ) {
                    Text("Elimină din proiect")
                }
                Button(
                    onClick = { onExportProject(project) },
                    modifier = Modifier.weight(1f),
                    enabled = !isBusy
                ) {
                    Text("Exportă montajul")
                }
            }
            Text(
                "Exportă clipurile în ordinea de pe timeline, cu tăierile salvate. Se creează un videoclip nou; originalele nu sunt modificate.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 12.sp,
                lineHeight = 17.sp
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    "BIBLIOTECA FOTO",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Păstrează fotografiile asociate proiectului. Fișierele originale rămân pe dispozitiv.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 12.sp
                )
                OutlinedButton(onClick = onImportImages, enabled = !isBusy) {
                    Text("+ Importă fotografii")
                }
                if (project.mediaAssets.isEmpty()) {
                    Text("Nu ai adăugat fotografii în acest proiect.")
                } else {
                    project.mediaAssets.forEach { asset ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MediaAssetThumbnail(
                                sourceUri = asset.sourceUri,
                                modifier = Modifier.size(58.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(asset.displayName, maxLines = 1)
                                Text(
                                    "${asset.mimeType} • ${(asset.sizeBytes / 1024L).coerceAtLeast(1L)} KB",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                            Column {
                                TextButton(
                                    onClick = { onAddImageToTimeline(asset) },
                                    enabled = !isBusy
                                ) { Text("În montaj") }
                                TextButton(
                                    onClick = { onDeleteMediaAsset(asset.id) },
                                    enabled = !isBusy
                                ) { Text("Elimină") }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MediaAssetThumbnail(
    sourceUri: String,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop
) {
    val context = LocalContext.current
    val bitmap = produceState<android.graphics.Bitmap?>(initialValue = null, sourceUri) {
        value = withContext(Dispatchers.IO) {
            val uri = sourceUri.toUri()
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            runCatching {
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                var sampleSize = 1
                while (bounds.outWidth / sampleSize > 256 ||
                    bounds.outHeight / sampleSize > 256
                ) {
                    sampleSize *= 2
                }
                val options = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, options)
                }
            }.getOrNull()
        }
    }.value

    if (bitmap != null) {
        Image(
            bitmap = bitmap!!.asImageBitmap(),
            contentDescription = "Previzualizare fotografie",
            modifier = modifier.clip(RoundedCornerShape(10.dp)),
            contentScale = contentScale
        )
    } else {
        Box(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(MaterialTheme.colorScheme.surfaceVariant),
            contentAlignment = Alignment.Center
        ) {
            Text("IMG", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
    }
}

@Composable
private fun TrimControls(
    clip: VideoClip,
    isBusy: Boolean,
    onTrimClip: (VideoClip, Long, Long) -> Unit
) {
    var trimRange by remember(clip.id, clip.trimStartMs, clip.trimEndMs) {
        mutableStateOf(clip.trimStartMs.toFloat()..clip.trimEndMs.toFloat())
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text("TĂIERE", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
            RangeSlider(
                value = trimRange,
                onValueChange = { trimRange = it },
                valueRange = 0f..clip.durationMs.toFloat(),
                onValueChangeFinished = {
                    val start = trimRange.start.toLong().coerceIn(0L, clip.durationMs - 1L)
                    val end = trimRange.endInclusive.toLong().coerceIn(start + 1L, clip.durationMs)
                    onTrimClip(clip, start, end)
                },
                enabled = !isBusy
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatTime(trimRange.start.toLong()), color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "Durată ${formatTime((trimRange.endInclusive - trimRange.start).toLong())}",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Medium
                )
                Text(formatTime(trimRange.endInclusive.toLong()), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun AdvancedClipControls(
        clip: VideoClip,
        isBusy: Boolean,
        onUpdateClipEffects: (VideoClip, TransitionType, Long, ColorFilter, Float, Float, Int) -> Unit
    ) {
        var transition by remember(clip.id) { mutableStateOf(clip.transitionType) }
        var transitionDuration by remember(clip.id) { mutableStateOf(clip.transitionDurationMs.toFloat()) }
        var filter by remember(clip.id) { mutableStateOf(clip.colorFilter) }
        var brightness by remember(clip.id) { mutableStateOf(clip.brightnessStart..clip.brightnessEnd) }
        var volume by remember(clip.id) { mutableStateOf(clip.volumePercent.toFloat()) }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("EFECTE ȘI TRANZIȚIE", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text("Filtru", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ColorFilter.NORMAL to "Normal",
                        ColorFilter.GRAYSCALE to "Alb-negru",
                        ColorFilter.INVERT to "Invers",
                        ColorFilter.BRIGHT to "Luminozitate"
                    ).forEach { (option, label) ->
                        FilterChip(
                            selected = filter == option,
                            onClick = {
                                filter = option
                                onUpdateClipEffects(
                                    clip,
                                    transition,
                                    transitionDuration.toLong(),
                                    option,
                                    brightness.start,
                                    brightness.endInclusive,
                                    volume.toInt()
                                )
                            },
                            label = { Text(label) },
                            enabled = !isBusy
                        )
                    }
                }
                Text("Tranziție", color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = transition == TransitionType.NONE,
                        onClick = {
                            transition = TransitionType.NONE
                            onUpdateClipEffects(clip, transition, 0L, filter, brightness.start, brightness.endInclusive, volume.toInt())
                        },
                        label = { Text("Fără") },
                        enabled = !isBusy
                    )
                    FilterChip(
                        selected = transition == TransitionType.FADE,
                        onClick = {
                            transition = TransitionType.FADE
                            val duration = maxOf(transitionDuration.toLong(), 500L)
                            transitionDuration = duration.toFloat()
                            onUpdateClipEffects(clip, transition, duration, filter, brightness.start, brightness.endInclusive, volume.toInt())
                        },
                        label = { Text("Fade") },
                        enabled = !isBusy
                    )
                }
                if (transition == TransitionType.FADE) {
                    Text("Durată fade: ${formatTime(transitionDuration.toLong())}")
                    Slider(
                        value = transitionDuration,
                        onValueChange = { transitionDuration = it.coerceIn(0f, 3000f) },
                        onValueChangeFinished = {
                            onUpdateClipEffects(
                                clip,
                                transition,
                                transitionDuration.toLong(),
                                filter,
                                brightness.start,
                                brightness.endInclusive,
                                volume.toInt()
                            )
                        },
                        valueRange = 0f..3000f,
                        enabled = !isBusy
                    )
                }
                Text("Luminozitate (keyframe)")
                RangeSlider(
                    value = brightness,
                    onValueChange = { brightness = it },
                    onValueChangeFinished = {
                        onUpdateClipEffects(
                            clip,
                            transition,
                            transitionDuration.toLong(),
                            filter,
                            brightness.start,
                            brightness.endInclusive,
                            volume.toInt()
                        )
                    },
                    valueRange = -0.5f..0.5f,
                    enabled = !isBusy
                )
                if (clip.mediaType == ClipMediaType.VIDEO) {
                    Text("Volum clip: ${volume.toInt()}%")
                    Slider(
                        value = volume,
                        onValueChange = { volume = it },
                        onValueChangeFinished = {
                            onUpdateClipEffects(
                                clip,
                                transition,
                                transitionDuration.toLong(),
                                filter,
                                brightness.start,
                                brightness.endInclusive,
                                volume.toInt()
                            )
                        },
                        valueRange = 0f..100f,
                        enabled = !isBusy
                    )
                }
            }
        }
    }

@Composable
private fun ExportProfileControls(
        project: VideoProject,
        isBusy: Boolean,
        onUpdateExportProfile: (String, ExportProfile) -> Unit
    ) {
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("PROFIL DE EXPORT", fontSize = 11.sp, fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        ExportProfile.FAST_720P to "Rapid 720p",
                        ExportProfile.BALANCED_1080P to "1080p",
                        ExportProfile.ORIGINAL_RESOLUTION to "Original"
                    ).forEach { (profile, label) ->
                        FilterChip(
                            selected = project.exportProfile == profile,
                            onClick = { onUpdateExportProfile(project.id, profile) },
                            label = { Text(label) },
                            enabled = !isBusy
                        )
                    }
                }
            }
        }
    }

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = milliseconds.coerceAtLeast(0L) / 1_000L
    val seconds = totalSeconds % 60
    val minutes = (totalSeconds / 60) % 60
    val hours = totalSeconds / 3_600
    return if (hours > 0) {
        "%d:%02d:%02d".format(hours, minutes, seconds)
    } else {
        "%02d:%02d".format(minutes, seconds)
    }
}
