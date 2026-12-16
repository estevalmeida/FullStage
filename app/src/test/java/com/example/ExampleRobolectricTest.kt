package com.example

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import com.example.model.NowPlayingTrack
import com.example.model.PlaybackSource
import com.example.ui.NowPlayingUiState
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.theme.FullStageTheme
import com.example.util.AlbumColorExtractor
import com.example.util.formatDurationMs
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `app name matches FullStage`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("FullStage", appName)
  }

  @Test
  fun `formatDurationMs formats minutes and hours cleanly`() {
    assertEquals("0:00", formatDurationMs(0L))
    assertEquals("3:45", formatDurationMs(225_000L))
    assertEquals("1:02:05", formatDurationMs(3_725_000L))
  }

  @Test
  fun `album color extractor derives atmospheric palette from bitmap`() = runBlocking {
    val bitmap = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
    bitmap.eraseColor(AndroidColor.rgb(29, 185, 84))
    val palette = AlbumColorExtractor.extractPalette(bitmap)
    assertNotEquals(0, palette.primaryGlow.value.toInt())
  }

  @Test
  fun `now playing screen renders active track controls and metadata`() {
    val track =
      NowPlayingTrack(
        id = "track_1",
        title = "Midnight City",
        artist = "M83",
        album = "Hurry Up, We're Dreaming",
        contextLabel = "Hurry Up, We're Dreaming",
        deviceName = "Spotify • Este dispositivo",
        durationMs = 243_000L,
        positionMs = 64_000L,
        isPlaying = true,
        source = PlaybackSource.LOCAL_SPOTIFY,
      )

    composeTestRule.setContent {
      FullStageTheme {
        NowPlayingScreen(
          uiState =
            NowPlayingUiState(
              track = track,
              livePositionMs = 64_000L,
              hasNotificationAccess = true,
            ),
          onPlayPause = {},
          onPrevious = {},
          onNext = {},
          onSeekTo = {},
          onToggleShuffle = {},
          onCycleRepeat = {},
          onToggleLike = {},
          onVolumeChange = {},
          onToggleMute = {},
          onCycleLayoutMode = {},
          onLayoutModeChange = {},
          onToggleFullscreen = {},
          onKeepScreenOnChange = {},
          onAutoHideChange = {},
          onShowClockChange = {},
          onShowVisualizerChange = {},
          onDetectAnyPlayerChange = {},
          onOpenNotificationAccess = {},
          onOpenSpotifyApp = {},
          onConnectSpotify = {},
          onDisconnectSpotify = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Midnight City").assertIsDisplayed()
    composeTestRule.onNodeWithText("M83").assertIsDisplayed()
    composeTestRule.onNodeWithTag("play_pause_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("seek_slider").assertIsDisplayed()
    composeTestRule.onNodeWithTag("volume_slider").assertIsDisplayed()
  }
}
