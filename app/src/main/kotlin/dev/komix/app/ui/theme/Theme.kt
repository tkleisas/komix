package dev.komix.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Suppress("MagicNumber") // ARGB literals are the theme tokens.
private val KomixColors = lightColorScheme(
    primary = Color(0xFF2B5F8A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD6E6F2),
    onPrimaryContainer = Color(0xFF0B2A42),
    secondary = Color(0xFF8A5A2B),
    onSecondary = Color.White,
    surface = Color(0xFFF7F4EE),
    onSurface = Color(0xFF1C1B18),
    surfaceVariant = Color(0xFFE8E2D8),
    onSurfaceVariant = Color(0xFF4A463F),
    background = Color(0xFFE8E2D8),
    onBackground = Color(0xFF1C1B18)
)

@Composable
fun KomixTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KomixColors,
        content = content
    )
}
