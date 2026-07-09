package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColorScheme = darkColorScheme(
    primary = ObsidianPrimary,
    onPrimary = Color.Black, // Since primary is D0BCFF (light purple), text on it should be black or dark for readability
    secondary = ObsidianSecondary,
    onSecondary = Color.Black, // Since secondary is BBC3FF (cool lavender), text on it should be dark
    tertiary = ObsidianAccent,
    onTertiary = Color.Black, // Since tertiary is EFB8C8 (soft pink), text on it should be dark
    background = ObsidianBg,
    onBackground = ObsidianTextPrimary,
    surface = ObsidianSurface,
    onSurface = ObsidianTextPrimary,
    surfaceVariant = ObsidianSurfaceVariant,
    onSurfaceVariant = ObsidianTextSecondary,
    outline = ObsidianCardBorder,
    outlineVariant = ObsidianTextMuted
)

@Composable
fun MyApplicationTheme(
    darkTheme: Boolean = true, // Force dark theme for a cinematic media center feel
    dynamicColor: Boolean = false, // Disable dynamic colors to preserve branding consistency
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DarkColorScheme,
        typography = Typography,
        content = content
    )
}
