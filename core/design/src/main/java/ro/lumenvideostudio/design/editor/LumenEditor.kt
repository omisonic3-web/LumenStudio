package ro.lumenvideostudio.design.editor

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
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
    val contrast: Float = 0f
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
            .padding(horizontal = 18.dp, vertical = 18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            OutlinedButton(onClick = onBack) { Text("‹  Proiecte") }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("LUMEN STUDIO", color = MaterialTheme.colorScheme.primary,
                    fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Text(projectName, color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 20.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }

        Card(
            Modifier.fillMaxWidth().weight(0.9f),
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
            Modifier.fillMaxWidth().weight(0.8f),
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
                                Uri.parse(uri).lastPathSegment?.substringAfterLast('/') ?: "Material media",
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
                            onAdjust = { brightness, contrast -> onAdjustTimelineClip(selectedClip.uri, brightness, contrast) }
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
    onAdjust: (Float, Float) -> Unit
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
            Text(Uri.parse(clip.uri).lastPathSegment?.substringAfterLast('/') ?: "Clip media",
                Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp, maxLines = 1)
            if (clip.mediaType == "VIDEO" || clip.mediaType == "IMAGE") {
                OutlinedButton(onClick = onRotate) { Text("Rotește 90°") }
            }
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
                    val label = Uri.parse(clip.uri).lastPathSegment
                        ?.substringAfterLast('/')?.take(16) ?: "Clip ${index + 1}"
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
