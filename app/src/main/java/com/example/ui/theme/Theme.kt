package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = NeonCyan,
    secondary = NeonPurple,
    tertiary = NeonPink,
    background = ObsidianBackground,
    surface = CardSurfaceDark,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    primaryContainer = NeonBlue,
    onPrimaryContainer = Color.White,
    surfaceVariant = CardSurfaceTranslucent,
    onSurfaceVariant = TextSecondary
)

@Composable
fun EmotionAITheme(
    content: @Composable () -> Unit
) {
    // We enforce dark mode by default for the premium futuristic vibe
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
