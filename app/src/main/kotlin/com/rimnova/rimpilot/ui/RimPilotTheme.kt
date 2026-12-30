package com.rimnova.rimpilot.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

@Composable
fun RimPilotTheme(content: @Composable () -> Unit) {
    val colors = if (isSystemInDarkTheme()) darkColorScheme(
        primary = Color(0xFF83E0B8), onPrimary = Color(0xFF06251B),
        secondary = Color(0xFFB7CBBF), background = Color(0xFF0D1215),
        surface = Color(0xFF151D20), surfaceVariant = Color(0xFF202A2D),
        onSurface = Color(0xFFE7F0EC), onSurfaceVariant = Color(0xFFB5C4BE),
        error = Color(0xFFFF8C84)
    ) else lightColorScheme(
        primary = Color(0xFF006B50), onPrimary = Color.White,
        secondary = Color(0xFF42665A), background = Color(0xFFF5F8F6),
        surface = Color.White, surfaceVariant = Color(0xFFE9F0EC),
        onSurface = Color(0xFF18211D), onSurfaceVariant = Color(0xFF47564F),
        error = Color(0xFFB3261E)
    )
    MaterialTheme(colorScheme = colors, content = content)
}
