package com.procut.studio.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val ProCutColors = darkColorScheme(
    primary = Color(0xFF3DDBC4),
    onPrimary = Color(0xFF00382F),
    secondary = Color(0xFFFF8A65),
    background = Color(0xFF0E1013),
    onBackground = Color(0xFFE6E9EE),
    surface = Color(0xFF14171C),
    onSurface = Color(0xFFE6E9EE),
    surfaceVariant = Color(0xFF1E232B),
    onSurfaceVariant = Color(0xFFA9B1BD),
    error = Color(0xFFFF6B6B),
)

@Composable
fun ProCutTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ProCutColors, content = content)
}
