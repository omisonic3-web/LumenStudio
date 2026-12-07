package ro.lumenvideostudio.design.editor

import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun LumenEditor(
    projectName: String,
    mediaUris: List<String>,
    videoUris: List<String>,
    selectedVideoUri: String?,
    videoPreview: @Composable () -> Unit,
    onSelectVideo: (String) -> Unit,
    onBack: () -> Unit,
    onImportMedia: () -> Unit,
    onRemoveMedia: (String) -> Unit
) {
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
            Modifier.fillMaxWidth().weight(1f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            if (mediaUris.isEmpty()) {
                Box(Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
                    Text("Acest proiect nu are încă materiale. Importă videoclipuri, imagini sau sunet.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp)
                }
            } else {
                LazyColumn(Modifier.fillMaxSize().padding(horizontal = 14.dp)) {
                    items(mediaUris, key = { it }) { uri ->
                        Row(Modifier.fillMaxWidth().padding(vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(38.dp).background(
                                MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(10.dp)
                            ), contentAlignment = Alignment.Center) {
                                Text("▶", color = MaterialTheme.colorScheme.primary)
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
                            OutlinedButton(onClick = { onRemoveMedia(uri) }) { Text("Elimină") }
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.surfaceVariant)
                    }
                }
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("TIMELINE", color = MaterialTheme.colorScheme.onSurface,
                fontSize = 12.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.5.sp)
            Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
                Column(Modifier.padding(14.dp)) {
                    Text("VIDEO 1", color = MaterialTheme.colorScheme.primary,
                        fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(Modifier.height(7.dp))
                    Box(Modifier.fillMaxWidth().height(34.dp).background(
                        MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(8.dp)
                    ), contentAlignment = Alignment.CenterStart) {
                        Text(
                            if (mediaUris.isEmpty()) "  Adaugă un clip pentru a începe montajul"
                            else "  ${mediaUris.size} material(e) pregătite pentru timeline",
                            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("Pistele și instrumentele de tăiere vor fi activate în etapa următoare.",
                        color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 11.sp)
                }
            }
        }
    }
}
