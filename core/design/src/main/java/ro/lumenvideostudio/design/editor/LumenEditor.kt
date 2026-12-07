package ro.lumenvideostudio.design.editor

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class EditorTimelineClip(val uri: String, val isVideo: Boolean)

@Composable
fun LumenEditor(
    projectName: String,
    mediaUris: List<String>,
    videoUris: List<String>,
    selectedVideoUri: String?,
    videoPreview: @Composable () -> Unit,
    timelineClips: List<EditorTimelineClip>,
    onSelectVideo: (String) -> Unit,
    onAddToTimeline: (String) -> Unit,
    onRemoveTimelineClip: (String) -> Unit,
    onMoveTimelineClip: (String, Int) -> Unit,
    onBack: () -> Unit,
    onImportMedia: () -> Unit,
    onRemoveMedia: (String) -> Unit
) {
    val videoClips = timelineClips.filter { it.isVideo }
    val audioClips = timelineClips.filterNot { it.isVideo }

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
                if (selectedVideoUri != null) {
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
                Text("${timelineClips.size} clip(uri)", color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontSize = 11.sp)
            }
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    TimelineTrack(
                        title = "VIDEO",
                        clips = videoClips,
                        onRemove = onRemoveTimelineClip,
                        onMove = onMoveTimelineClip
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    TimelineTrack(
                        title = "AUDIO",
                        clips = audioClips,
                        onRemove = onRemoveTimelineClip,
                        onMove = onMoveTimelineClip
                    )
                    if (timelineClips.isEmpty()) {
                        Text("Adaugă materiale din listă pentru a începe montajul.",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineTrack(
    title: String,
    clips: List<EditorTimelineClip>,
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
                    Card(
                        shape = RoundedCornerShape(10.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = if (title == "VIDEO") Color(0xFF243B50)
                            else Color(0xFF3B304A)
                        )
                    ) {
                        Column(Modifier.widthIn(min = 112.dp).padding(8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(label, color = Color.White, fontSize = 10.sp, maxLines = 1)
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
