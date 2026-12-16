package com.example.model

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color

enum class PlaybackSource {
  LOCAL_SPOTIFY,
  LOCAL_OTHER,
  SPOTIFY_CONNECT,
  NONE,
}

enum class RepeatMode {
  OFF,
  CONTEXT,
  TRACK,
}

enum class LayoutOrientationMode {
  AUTO,
  LANDSCAPE_PC,
  PORTRAIT,
}

data class NowPlayingTrack(
  val id: String,
  val title: String,
  val artist: String,
  val album: String,
  val contextLabel: String,
  val deviceName: String,
  val albumArtBitmap: Bitmap? = null,
  val albumArtUrl: String? = null,
  val durationMs: Long = 0L,
  val positionMs: Long = 0L,
  val positionUpdatedAtElapsedMs: Long = 0L,
  val playbackSpeed: Float = 1f,
  val isPlaying: Boolean = false,
  val isShuffle: Boolean = false,
  val repeatMode: RepeatMode = RepeatMode.OFF,
  val isLiked: Boolean = false,
  val canSeek: Boolean = true,
  val canSkipNext: Boolean = true,
  val canSkipPrevious: Boolean = true,
  val source: PlaybackSource = PlaybackSource.NONE,
)

data class QueueTrack(
  val id: String,
  val title: String,
  val artist: String,
  val albumArtUrl: String?,
  val durationMs: Long,
)

data class StagePreferences(
  val keepScreenOn: Boolean = true,
  val autoHideControls: Boolean = true,
  val showClock: Boolean = true,
  val showVisualizer: Boolean = true,
  val detectAnyPlayer: Boolean = true,
  val layoutMode: LayoutOrientationMode = LayoutOrientationMode.AUTO,
  val immersiveFullscreen: Boolean = true,
)

data class DynamicPaletteColors(
  val primaryGlow: Color = Color(0xFF1DB954),
  val secondaryGlow: Color = Color(0xFF134E4A),
  val deepBase: Color = Color(0xFF0A0A0A),
)
