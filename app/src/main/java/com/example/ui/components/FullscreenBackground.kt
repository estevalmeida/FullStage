package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import com.example.model.DynamicPaletteColors

@Composable
fun FullscreenBackground(
  palette: DynamicPaletteColors,
  modifier: Modifier = Modifier,
) {
  val primaryGlow by
    animateColorAsState(
      targetValue = palette.primaryGlow,
      animationSpec = tween(durationMillis = 950),
      label = "primaryGlow",
    )
  val secondaryGlow by
    animateColorAsState(
      targetValue = palette.secondaryGlow,
      animationSpec = tween(durationMillis = 950),
      label = "secondaryGlow",
    )
  val deepBase by
    animateColorAsState(
      targetValue = palette.deepBase,
      animationSpec = tween(durationMillis = 950),
      label = "deepBase",
    )
  val fallbackObsidian = MaterialTheme.colorScheme.background

  Box(modifier = modifier.fillMaxSize().background(deepBase)) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      // Base vertical wash matching Spotify Desktop fullscreen mood
      drawRect(
        brush =
          Brush.verticalGradient(
            colors =
              listOf(
                primaryGlow.copy(alpha = 0.58f),
                deepBase.copy(alpha = 0.92f),
                fallbackObsidian.copy(alpha = 0.98f),
              ),
            startY = 0f,
            endY = size.height,
          )
      )

      // Upper-left radial ambient bloom behind album artwork
      drawRect(
        brush =
          Brush.radialGradient(
            colors = listOf(primaryGlow.copy(alpha = 0.45f), Color.Transparent),
            center = Offset(size.width * 0.28f, size.height * 0.36f),
            radius = maxOf(size.width, size.height) * 0.65f,
          )
      )

      // Subtle contrasting secondary glow on the opposite corner
      drawRect(
        brush =
          Brush.radialGradient(
            colors = listOf(secondaryGlow.copy(alpha = 0.32f), Color.Transparent),
            center = Offset(size.width * 0.82f, size.height * 0.25f),
            radius = maxOf(size.width, size.height) * 0.55f,
          )
      )

      // Bottom scrim ensuring crisp white contrast for transport dock
      drawRect(
        brush =
          Brush.verticalGradient(
            colors = listOf(Color.Transparent, fallbackObsidian.copy(alpha = 0.78f)),
            startY = size.height * 0.52f,
            endY = size.height,
          )
      )
    }
  }
}
