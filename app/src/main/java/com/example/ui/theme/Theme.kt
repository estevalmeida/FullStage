package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val FullStageColorScheme =
  darkColorScheme(
    primary = SpotifyEmerald,
    onPrimary = StageObsidian,
    primaryContainer = SpotifyEmeraldBright,
    onPrimaryContainer = StageObsidian,
    secondary = StageInkSecondary,
    onSecondary = StageObsidian,
    background = StageObsidian,
    onBackground = StageInkPrimary,
    surface = StageSurface,
    onSurface = StageInkPrimary,
    surfaceVariant = StageSurfaceElevated,
    onSurfaceVariant = StageInkSecondary,
    outline = StageOutline,
    error = StageError,
  )

@Composable
fun FullStageTheme(content: @Composable () -> Unit) {
  MaterialTheme(
    colorScheme = FullStageColorScheme,
    typography = StageTypography,
    content = content,
  )
}
