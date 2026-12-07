package ro.lumenvideostudio.design.editor

import android.net.Uri
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.provider.OpenableColumns
import androidx.compose.foundation.Image
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class EditorTimelineClip(
    val uri: String,
    val mediaType: String,
    val durationMs: Long,
    val trimStartMs: Long,
    val trimEndMs: Long,
    val rotationDegrees: Int = 0,
    val brightness: Float = 0f,
    val contrast: Float = 0f,
    val volume: Float = 1f
)

@Composable
fun LumenEditor(
    projectName: String,
    mediaUris: List<String>,
    videoUris: List<String>,
    selectedVideoUri: String?,
    videoPreview: @Composable () -> Unit,
    timelineClips: List<EditorTimelineClip>,
    onSelectVideo: (String) -> Unit,
    onSelectTimelineClip: (String) -> Unit,
    onAddToTimeline: (String) -> Unit,
    onTrimTimelineClip: (String, Long, Long) -> Unit,
    onRotateTimelineClip: (String) -> Unit,
    onAdjustTimelineClip: (String, Float, Float) -> Unit,
    onVolumeTimelineClip: (String, Float) -> Unit,
    onRemoveTimelineClip: (String) -> Unit,
    onMoveTimelineClip: (String, Int) -> Unit,
    onExportTimeline: () -> Unit,
    exportStatus: String,
    exporting: Boolean,
    onBack: () -> Unit,
    onImportMedia: () -> Unit,
    onRemoveMedia: (String) -> Unit
) {
    var selectedClipUri by remember(projectName) { mutableStateOf<String?>(null) }
    val videoClips = timelineClips.filter { it.mediaType == "VIDEO" }
    val audioClips = timelineClips.filter { it.mediaType == "AUDIO" }
    val imageClips = timelineClips.filter { it.mediaType == "IMAGE" }
    val otherClips = timelineClips.filter { it.mediaType == "OTHER" }
    val selectedClip = timelineClips.firstOrNull { it.uri == selectedClipUri }
        ?: timelineClips.firstOrNull()

    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 18.dp, vertical = 12.dp)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top)),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("‹  Proiecte") }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("LUMEN STUDIO", color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(projectName, color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 18.sp, fontWeight = FontWeight.Bold, maxLines = 2,
                    lineHeight = 21.sp)
            }
        }

        Card(
            Modifier.fillMaxWidth().height(220.dp),
            shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101820))
        ) {
            Box(Modifier.fillMaxSize()) {
                if (selectedVideoUri != null || timelineClips.any {
                        it.mediaType == "VIDEO" || it.mediaType == "IMAGE"
                    }) {
                    videoPreview()
                } else {
                    Column(
                        Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text("▶", color = Color(0xFFE7B85B), fontSize = 42.sp)
                        Spacer(Modifier.height(12.dp))
                        Text("PREVIEW VIDEO", color = Color.White, fontSize = 12.sp,
                            fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                        Spacer(Modifier.height(5.dp))
                        Text("Selectează un videoclip din materialele proiectului.",
                            color = Color(0xFFB7C0C8), fontSize = 12.sp)
                    }
                }
            }
        }

        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("MEDIA PROIECTULUI", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Button(onClick = onImportMedia) { Text("＋ Importă") }
        }

        Card(
            Modifier.fillMaxWidth().heightIn(min = 100.dp, max = 190.dp),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            if (mediaUris.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text("Acest proiect nu are încă materiale. Importă videoclipuri, imagini sau sunet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            } else {
                androidx.compose.foundation.lazy.LazyColumn(
                    Modifier.fillMaxSize().padding(horizontal = 14.dp)
                ) {
                    items(mediaUris.size, key = { mediaUris[it] }) { index ->
                        val uri = mediaUris[index]
                        Row(Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).background(
                                MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)
                            ), contentAlignment = Alignment.Center) {
                                Text(if (uri in videoUris) "▶" else "♫",
                                    color = MaterialTheme.colorScheme.primary)
                            }
                            Spacer(Modifier.width(12.dp))
                            Text(
                                mediaDisplayName(LocalContext.current, uri),
                                Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface,
                                fontSize = 12.sp, maxLines = 2
                            )
                            if (uri in videoUris) {
                                TextButton(onClick = { onSelectVideo(uri) }) {
                                    Text(if (uri == selectedVideoUri) "Selectat" else "Preview")
                                }
                            }
                            TextButton(onClick = { onAddToTimeline(uri) },
                                enabled = timelineClips.none { it.uri == uri }) {
                                Text(if (timelineClips.any { it.uri == uri }) "Adăugat" else "＋ Timeline")
                            }
                            OutlinedButton(onClick = { onRemoveMedia(uri) }) { Text("×") }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween) {
                Text("TIMELINE", color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("${timelineClips.size} clip(uri)", color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 11.sp)
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = onExportTimeline,
                        enabled = !exporting && (videoClips.isNotEmpty() || imageClips.isNotEmpty())
                    ) { Text(if (exporting) "Export..." else "Exportă MP4") }
                }
            }
            if (exportStatus.isNotBlank()) {
                Text(exportStatus, color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
            }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimelineTrack(
                        title = "VIDEO",
                        clips = videoClips,
                        selectedUri = selectedClip?.uri,
                        onSelect = { selectedClipUri = it; onSelectTimelineClip(it) },
                        onRemove = onRemoveTimelineClip,
                        onMove = onMoveTimelineClip
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    TimelineTrack(
                        title = "AUDIO",
                        clips = audioClips,
                        selectedUri = selectedClip?.uri,
                        onSelect = { selectedClipUri = it },
                        onRemove = onRemoveTimelineClip,
                        onMove = onMoveTimelineClip
                    )
                    if (imageClips.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        TimelineTrack(
                            title = "IMAGINI",
                            clips = imageClips,
                            selectedUri = selectedClip?.uri,
                            onSelect = { selectedClipUri = it },
                            onRemove = onRemoveTimelineClip,
                            onMove = onMoveTimelineClip
                        )
                    }
                    if (otherClips.isNotEmpty()) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        TimelineTrack(
                            title = "ALTE",
                            clips = otherClips,
                            selectedUri = selectedClip?.uri,
                            onSelect = { selectedClipUri = it },
                            onRemove = onRemoveTimelineClip,
                            onMove = onMoveTimelineClip
                        )
                    }
                    if (timelineClips.isEmpty()) {
                        Text("Adaugă materiale din listă pentru a începe montajul.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    } else if (selectedClip != null) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                        TrimControls(
                            clip = selectedClip,
                            onTrim = { start, end ->
                                onTrimTimelineClip(selectedClip.uri, start, end)
                            },
                            onRotate = { onRotateTimelineClip(selectedClip.uri) },
                            onAdjust = { brightness, contrast -> onAdjustTimelineClip(selectedClip.uri, brightness, contrast) },
                            onVolume = { volume -> onVolumeTimelineClip(selectedClip.uri, volume) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrimControls(
    clip: EditorTimelineClip,
    onTrim: (Long, Long) -> Unit,
    onRotate: () -> Unit,
    onAdjust: (Float, Float) -> Unit,
    onVolume: (Float) -> Unit
) {
    val duration = clip.durationMs
    val canTrim = duration > 1L
    val start = clip.trimStartMs.coerceIn(0L, (duration - 1L).coerceAtLeast(0L))
    val end = if (duration > 0L) {
        clip.trimEndMs.coerceIn(start + 1L, duration)
    } else {
        0L
    }

    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
        Text("TAIERE CLIP SELECTAT", color = MaterialTheme.colorScheme.primary,
            fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text(mediaDisplayName(LocalContext.current, clip.uri),
                Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp, maxLines = 2)
            if (clip.mediaType == "VIDEO" || clip.mediaType == "IMAGE") {
                OutlinedButton(onClick = onRotate) { Text("Rotește 90°") }
            }
        }
        if (clip.mediaType == "AUDIO" || clip.mediaType == "VIDEO") {
            Text("Volum: ${(clip.volume * 100).toInt()}%",
                color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
            Slider(value = clip.volume, onValueChange = onVolume, valueRange = 0f..1f)
        }
        if (clip.mediaType == "VIDEO" || clip.mediaType == "IMAGE") {
            Text("Rotire: ${clip.rotationDegrees}°", color = MaterialTheme.colorScheme.primary,
                fontSize = 11.sp)
            Text("AJUSTĂRI VIDEO", color = MaterialTheme.colorScheme.primary,
                fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.1.sp)
            Text("Luminozitate: ${(clip.brightness * 100).toInt()}%",
                color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
            Slider(value = clip.brightness, onValueChange = { onAdjust(it, clip.contrast) },
                valueRange = -1f..1f)
            Text("Contrast: ${(clip.contrast * 100).toInt()}%",
                color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp)
            Slider(value = clip.contrast, onValueChange = { onAdjust(clip.brightness, it) },
                valueRange = -1f..1f)
            Text("Ajustările se salvează în proiect și se aplică la preview și export.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Durată: ${formatTime(duration)}", color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp)
            Text("Selectat: ${formatTime((end - start).coerceAtLeast(0L))}",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
        }
        if (canTrim) {
            Text("Început: ${formatTime(start)}", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp)
            Slider(
                value = start.toFloat(),
                onValueChange = { value ->
                    val newStart = value.toLong().coerceIn(0L, end - 1L)
                    onTrim(newStart, end)
                },
                valueRange = 0f..(duration - 1L).toFloat()
            )
            Text("Sfârșit: ${formatTime(end)}", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 11.sp)
            Slider(
                value = end.toFloat(),
                onValueChange = { value ->
                    val newEnd = value.toLong().coerceIn(start + 1L, duration)
                    onTrim(start, newEnd)
                },
                valueRange = (start + 1L).toFloat()..duration.toFloat()
            )
            Text("Intervalul ales se salvează în proiect. Fișierul original rămâne nemodificat.",
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
        } else {
            Text(
                if (duration == 0L) {
                    "Durata nu a putut fi citită. Acest clip nu poate fi ajustat încă."
                } else {
                    "Clip prea scurt pentru ajustare."
                },
                color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun TimelineTrack(
    title: String,
    clips: List<EditorTimelineClip>,
    selectedUri: String?,
    onSelect: (String) -> Unit,
    onRemove: (String) -> Unit,
    onMove: (String, Int) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(title, color = MaterialTheme.colorScheme.primary,
            fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
        if (clips.isEmpty()) {
            Text("—  Niciun clip adăugat", color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 11.sp)
        } else {
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                clips.forEachIndexed { index, clip ->
                    val label = mediaDisplayName(LocalContext.current, clip.uri).take(22)
                    val isSelected = clip.uri == selectedUri
                    Card(
                        modifier = Modifier.widthIn(min = 112.dp).clickable { onSelect(clip.uri) },
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                title == "VIDEO" -> Color(0xFF243B50)
                                title == "AUDIO" -> Color(0xFF3B304A)
                                else -> Color(0xFF365044)
                            }
                        )
                    ) {
                        Column(Modifier.padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ClipThumbnail(clip.uri, Modifier.fillMaxWidth().height(58.dp))
                            Text(label, color = Color.White, fontSize = 10.sp, maxLines = 1)
                            Text(
                                formatTime((clip.trimEndMs - clip.trimStartMs).coerceAtLeast(0L)),
                                color = Color(0xFFD8E0E7), fontSize = 9.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                TextButton(
                                    onClick = { onMove(clip.uri, -1) },
                                    enabled = index > 0,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) { Text("←", color = Color.White) }
                                TextButton(
                                    onClick = { onMove(clip.uri, 1) },
                                    enabled = index < clips.lastIndex,
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) { Text("→", color = Color.White) }
                                TextButton(
                                    onClick = { onRemove(clip.uri) },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp)
                                ) { Text("×", color = Color.White) }
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun formatTime(milliseconds: Long): String {
    val totalSeconds = (milliseconds.coerceAtLeast(0L) / 1_000L)
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (milliseconds.coerceAtLeast(0L) % 1_000L) / 100L
    return "%02d:%02d.%d".format(minutes, seconds, tenths)
}


@Composable
private fun ClipThumbnail(uri: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, uri) {
        value = withContext(Dispatchers.IO) {
            val parsed = Uri.parse(uri)
            if (parsed.scheme == "content" && parsed.toString().contains("/video/")) {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, parsed)
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } catch (_: Exception) {
                    null
                } finally {
                    try { retriever.release() } catch (_: Exception) { }
                }
            } else {
                try {
                    context.contentResolver.openInputStream(parsed)?.use { stream -> BitmapFactory.decodeStream(stream) }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }
    Box(modifier.background(Color(0xFF171A20), RoundedCornerShape(7.dp)),
        contentAlignment = Alignment.Center) {
        if (bitmap != null) {
            Image(bitmap!!.asImageBitmap(), contentDescription = "Miniatură media",
                modifier = Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        } else {
            Text(if (uri.contains("/audio/")) "♫" else "▶",
                color = Color(0xFFFFB947), fontSize = 20.sp)
        }
    }
}

private fun mediaDisplayName(context: Context, rawUri: String): String {
    val uri = Uri.parse(rawUri)
    return try {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME),
            null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0) cursor.getString(index)?.takeIf { it.isNotBlank() } else null
            } else null
        } ?: (uri.lastPathSegment?.substringAfterLast('/') ?: "Material media")
    } catch (_: Exception) {
        uri.lastPathSegment?.substringAfterLast('/') ?: "Material media"
    }
}
