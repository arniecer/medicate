package com.medicate.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val LightColors = lightColorScheme(
    primary = Color(0xFF4A6B53),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCEBE0),
    onPrimaryContainer = Color(0xFF162C1C),
    secondary = Color(0xFF637E69),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE5EEE7),
    onSecondaryContainer = Color(0xFF1F3224),
    tertiary = Color(0xFF4E7A74),
    onTertiary = Color(0xFFFFFFFF),
    background = Color(0xFFF8F9F7),
    onBackground = Color(0xFF1D221E),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF1D221E),
    surfaceVariant = Color(0xFFEEF2ED),
    onSurfaceVariant = Color(0xFF535F56),
    outline = Color(0xFFD3DAD4),
    outlineVariant = Color(0xFFE4E9E4)
)

private val DarkColors = darkColorScheme(
    primary = Color(0xFF9DC4A6),
    onPrimary = Color(0xFF13301B),
    primaryContainer = Color(0xFF2E4C36),
    onPrimaryContainer = Color(0xFFDCEBE0),
    secondary = Color(0xFFA9BFA9),
    onSecondary = Color(0xFF1B2E1F),
    secondaryContainer = Color(0xFF2C3E30),
    onSecondaryContainer = Color(0xFFE1ECE2),
    tertiary = Color(0xFF9ACBC4),
    onTertiary = Color(0xFF0E332E),
    background = Color(0xFF121613),
    onBackground = Color(0xFFE4E9E5),
    surface = Color(0xFF1A201B),
    onSurface = Color(0xFFE4E9E5),
    surfaceVariant = Color(0xFF242D26),
    onSurfaceVariant = Color(0xFFA1ACA3),
    outline = Color(0xFF3E4940),
    outlineVariant = Color(0xFF2D362F)
)

@Composable
fun MedicateTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) DarkColors else LightColors,
        content = content
    )
}
