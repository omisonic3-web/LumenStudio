package ro.lumenvideostudio.design

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LumenColors = darkColorScheme(
    primary = Color(0xFFFFB547),
    onPrimary = Color(0xFF211606),
    secondary = Color(0xFFB8C2CC),
    background = Color(0xFF111315),
    onBackground = Color(0xFFF4F5F6),
    surface = Color(0xFF252A2E),
    onSurface = Color(0xFFF4F5F6),
    surfaceVariant = Color(0xFF30363B),
    onSurfaceVariant = Color(0xFFB7BEC4)
)

@Composable
fun LumenTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = LumenColors, content = content)
}
