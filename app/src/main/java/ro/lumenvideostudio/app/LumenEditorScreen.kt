package ro.lumenvideostudio.app

import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import ro.lumenvideostudio.domain.model.VideoClip
import ro.lumenvideostudio.domain.model.VideoProject

@androidx.annotation.OptIn(markerClass = [UnstableApi::class])
@Composable
fun LumenEditorScreen(
    project: VideoProject,
    isBusy: Boolean,
    onBack: () -> Unit,
    onImportMedia: () -> Unit,
    onTrimClip: (VideoClip, Long, Long) -> Unit,
    onMoveClip: (VideoClip, Int) -> Unit,
    onRemoveClip: (VideoClip) -> Unit,
    onExportProject: (VideoProject) -> Unit
) {
    var selectedClipId by remember(project.id) {
        mutableStateOf(project.clips.firstOrNull()?.id)
    }
    val selectedClip = project.clips.firstOrNull { it.id == selectedClipId }
        ?: project.clips.firstOrNull()
    val context = LocalContext.current
    val player = remember(context) { ExoPlayer.Builder(context).build() }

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
        if (clip == null) {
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
            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(MaterialTheme.colorScheme.surface),
                factory = { viewContext ->
                    PlayerView(viewContext).apply {
                        this.player = player
                        useController = true
                    }
                }
            )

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
