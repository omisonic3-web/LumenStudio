package ro.lumenvideostudio.design.dashboard

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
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
fun LumenDashboard(onCreateProject: () -> Unit, onOpenMedia: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 22.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween) {
            Column {
                Text("LUMEN", color = MaterialTheme.colorScheme.primary, fontSize = 13.sp,
                    fontWeight = FontWeight.Bold, letterSpacing = 4.sp)
                Text("VIDEO STUDIO", color = MaterialTheme.colorScheme.onBackground,
                    fontSize = 25.sp, fontWeight = FontWeight.Bold, letterSpacing = 1.sp)
            }
            Box(Modifier.size(44.dp).background(MaterialTheme.colorScheme.surfaceVariant,
                RoundedCornerShape(14.dp)), contentAlignment = Alignment.Center) {
                Text("L", color = MaterialTheme.colorScheme.primary, fontSize = 23.sp,
                    fontWeight = FontWeight.Black)
            }
        }
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(22.dp)) {
                Text("STUDIO DE EDITARE", color = MaterialTheme.colorScheme.primary,
                    fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
                Spacer(Modifier.height(10.dp))
                Text("Ideile tale.\nControl total.", color = MaterialTheme.colorScheme.onSurface,
                    fontSize = 29.sp, lineHeight = 34.sp, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(10.dp))
                Text("Un spațiu profesional pentru proiectele tale video, construit pentru Android.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp,
                    lineHeight = 20.sp)
                Spacer(Modifier.height(20.dp))
                Button(onClick = onCreateProject, Modifier.fillMaxWidth().height(52.dp),
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color(0xFF211606))) {
                    Text("＋   Proiect nou", fontWeight = FontWeight.Bold)
                }
                Spacer(Modifier.height(10.dp))
                OutlinedButton(onClick = onOpenMedia, Modifier.fillMaxWidth().height(50.dp),
                    shape = RoundedCornerShape(15.dp)) { Text("Importă materiale") }
            }
        }
        Text("SPAȚIUL DE LUCRU", color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 11.sp, fontWeight = FontWeight.Bold, letterSpacing = 2.sp)
        Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)) {
            Column(Modifier.padding(18.dp)) {
                Text("Proiecte recente", color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.height(8.dp))
                Text("Nu există încă proiecte. Creează primul proiect pentru a începe.",
                    color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 13.sp,
                    lineHeight = 19.sp)
            }
        }
        Spacer(Modifier.weight(1f))
        Text("LUMEN VIDEO STUDIO  •  v0.1.0", Modifier.align(Alignment.CenterHorizontally),
            color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 10.sp, letterSpacing = 1.sp)
    }
}
