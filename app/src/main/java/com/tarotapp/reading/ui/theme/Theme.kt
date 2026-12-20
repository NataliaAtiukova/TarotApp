package com.tarotapp.reading.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Night = darkColorScheme(
    primary = Color(0xFFE8B993),
    onPrimary = Color(0xFF301D20),
    primaryContainer = Color(0xFF37262A),
    onPrimaryContainer = Color(0xFFF9E5D8),
    secondary = Color(0xFFE4B7A1),
    onSecondary = Color(0xFF341E1A),
    tertiary = Color(0xFFF2A9B6),
    background = Color(0xFF141218),
    onBackground = Color(0xFFF4EDE6),
    surface = Color(0xFF1C181F),
    onSurface = Color(0xFFF4EDE6),
    surfaceVariant = Color(0xFF2D222D),
    onSurfaceVariant = Color(0xFFCDBFC5),
    outline = Color(0xFF9A858C),
    outlineVariant = Color(0xFF49363D),
    error = Color(0xFFFFB4AB)
)

@Composable
fun TarotAppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Night, typography = Typography, shapes = Shapes, content = content)
}
