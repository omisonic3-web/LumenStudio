package ro.lumenvideostudio.design.editor

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

data class TimelineClip(val uri: String, val trimStartPercent: Int = 0, val trimEndPercent: Int = 100)

@Composable
fun LumenEditor(
    projectName: String,
    mediaUris: List<String>,
    videoUris: List<String>,
    timelineClips: List<TimelineClip>,
    selectedVideoUri: String?,
    videoPreview: @Composable () -> Unit,
    onSelectVideo: (String) -> Unit,
    onAddToTimeline: (String) -> Unit,
    onMoveTimelineClip: (String, Int) -> Unit,
    onRemoveTimelineClip: (String) -> Unit,
    onTrimTimelineClip: (String, Int, Int) -> Unit,
    onBack: () -> Unit,
    onImportMedia: () -> Unit,
    onRemoveMedia: (String) -> Unit
) {
    var editingClip by remember { mutableStateOf<TimelineClip?>(null) }
    Column(
        Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
        Card(Modifier.fillMaxWidth().weight(0.85f), shape = RoundedCornerShape(22.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF101820))) {
            Box(Modifier.fillMaxSize()) {
                if (selectedVideoUri != null) videoPreview()
                else Column(Modifier.align(Alignment.Center), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("▶", color = Color(0xFFE7B85B), fontSize = 42.sp)
                    Spacer(Modifier.height(8.dp))
                    Text("PREVIEW VIDEO", color = Color.White, fontSize = 12.sp,
                        fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                    Text("Selectează un videoclip din materiale.", color = Color(0xFFB7C0C8), fontSize = 12.sp)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("MEDIA PROIECTULUI", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Button(onClick = onImportMedia) { Text("＋ Importă") }
        }
        Card(Modifier.fillMaxWidth().weight(0.8f), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            if (mediaUris.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    Text("Acest proiect nu are încă materiale. Importă videoclipuri, imagini sau sunet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            } else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp)) {
                itemsIndexed(mediaUris, key = { _, uri -> uri }) { _, uri ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(if (uri in videoUris) "▶" else "▧", color = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(10.dp))
                        Text(Uri.parse(uri).lastPathSegment?.substringAfterLast('/') ?: "Material media",
                            Modifier.weight(1f), color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, maxLines = 2)
                        if (uri in videoUris) {
                            TextButton(onClick = { onSelectVideo(uri) }) {
                                Text(if (uri == selectedVideoUri) "Preview ✓" else "Preview")
                            }
                            TextButton(onClick = { onAddToTimeline(uri) }, enabled = timelineClips.none { it.uri == uri }) {
                                Text(if (timelineClips.any { it.uri == uri }) "În timeline" else "+ Clip")
                            }
                        }
                        TextButton(onClick = { onRemoveMedia(uri) }) { Text("×") }
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                }
            }
        }
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Text("TIMELINE · VIDEO 1", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.2.sp)
            Text("${timelineClips.size} clip(uri)", color = MaterialTheme.colorScheme.primary, fontSize = 11.sp)
        }
        Card(Modifier.fillMaxWidth().weight(0.9f), shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            if (timelineClips.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(14.dp), contentAlignment = Alignment.Center) {
                    Text("Adaugă videoclipuri din biblioteca proiectului pentru a începe montajul.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 12.sp)
                }
            } else LazyColumn(Modifier.fillMaxSize().padding(horizontal = 12.dp, vertical = 4.dp)) {
                itemsIndexed(timelineClips, key = { _, clip -> clip.uri }) { index, clip ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text("${index + 1}", color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(Modifier.width(8.dp))
                            Column(Modifier.weight(1f)) {
                                Text(Uri.parse(clip.uri).lastPathSegment?.substringAfterLast('/') ?: "Clip video",
                                    color = MaterialTheme.colorScheme.onSurface, fontSize = 11.sp, maxLines = 1)
                                Text("Decupaj: ${clip.trimStartPercent}% – ${clip.trimEndPercent}%",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp)
                            }
                            TextButton(onClick = { editingClip = clip }) { Text("Taie") }
                            TextButton(onClick = { onMoveTimelineClip(clip.uri, -1) }, enabled = index > 0) { Text("↑") }
                            TextButton(onClick = { onMoveTimelineClip(clip.uri, 1) }, enabled = index < timelineClips.lastIndex) { Text("↓") }
                            TextButton(onClick = { onRemoveTimelineClip(clip.uri) }) { Text("×") }
                        }
                        Row(Modifier.fillMaxWidth().height(9.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(5.dp))) {
                            Spacer(Modifier.weight(clip.trimStartPercent.coerceAtLeast(1).toFloat()))
                            Box(Modifier.weight((clip.trimEndPercent - clip.trimStartPercent).coerceAtLeast(1).toFloat())
                                .fillMaxHeight().background(MaterialTheme.colorScheme.primary, RoundedCornerShape(5.dp)))
                            Spacer(Modifier.weight((100 - clip.trimEndPercent).coerceAtLeast(1).toFloat()))
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }
    }
    editingClip?.let { clip ->
        var start by remember(clip.uri) { mutableFloatStateOf(clip.trimStartPercent.toFloat()) }
        var end by remember(clip.uri) { mutableFloatStateOf(clip.trimEndPercent.toFloat()) }
        AlertDialog(
            onDismissRequest = { editingClip = null },
            title = { Text("Decupare clip") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Punct de început: ${start.toInt()}%")
                    Slider(value = start, onValueChange = { start = it.coerceAtMost(end - 1f) }, valueRange = 0f..99f)
                    Text("Punct de final: ${end.toInt()}%")
                    Slider(value = end, onValueChange = { end = it.coerceAtLeast(start + 1f) }, valueRange = 1f..100f)
                    Text("Valorile de decupare se salvează în proiect. Aplicarea lor la redare și export urmează în etapa de procesare video.",
                        style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onTrimTimelineClip(clip.uri, start.toInt(), end.toInt())
                    editingClip = null
                }) { Text("Salvează") }
            },
            dismissButton = { TextButton(onClick = { editingClip = null }) { Text("Anulează") } }
        )
    }
}
