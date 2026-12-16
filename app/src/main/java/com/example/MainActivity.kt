package com.example

import android.content.Intent
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.example.model.LayoutOrientationMode
import com.example.ui.NowPlayingViewModel
import com.example.ui.screens.NowPlayingScreen
import com.example.ui.theme.FullStageTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

  private val viewModel: NowPlayingViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    WindowCompat.setDecorFitsSystemWindows(window, false)

    intent?.data?.let { viewModel.handleAuthRedirect(it) }

    setContent {
      val uiState by viewModel.uiState.collectAsStateWithLifecycle()

      // Keep screen awake when enabled (ideal for desk PC-style display)
      LaunchedEffect(uiState.preferences.keepScreenOn) {
        if (uiState.preferences.keepScreenOn) {
          window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
          window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
      }

      // Immersive fullscreen system bars control
      LaunchedEffect(uiState.preferences.immersiveFullscreen) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior =
          WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (uiState.preferences.immersiveFullscreen) {
          controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
          controller.show(WindowInsetsCompat.Type.systemBars())
        }
      }

      // Dynamic orientation mode (Auto / Horizontal PC / Portrait)
      LaunchedEffect(uiState.preferences.layoutMode) {
        requestedOrientation =
          when (uiState.preferences.layoutMode) {
            LayoutOrientationMode.AUTO -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            LayoutOrientationMode.LANDSCAPE_PC -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            LayoutOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
          }
      }

      FullStageTheme {
        NowPlayingScreen(
          uiState = uiState,
          onPlayPause = viewModel::playPause,
          onPrevious = viewModel::skipPrevious,
          onNext = viewModel::skipNext,
          onSeekTo = viewModel::seekTo,
          onToggleShuffle = viewModel::toggleShuffle,
          onCycleRepeat = viewModel::cycleRepeat,
          onToggleLike = viewModel::toggleLike,
          onVolumeChange = viewModel::setVolume,
          onToggleMute = viewModel::toggleMute,
          onCycleLayoutMode = viewModel::cycleLayoutMode,
          onLayoutModeChange = viewModel::setLayoutMode,
          onToggleFullscreen = viewModel::toggleImmersiveFullscreen,
          onKeepScreenOnChange = viewModel::setKeepScreenOn,
          onAutoHideChange = viewModel::setAutoHideControls,
          onShowClockChange = viewModel::setShowClock,
          onShowVisualizerChange = viewModel::setShowVisualizer,
          onDetectAnyPlayerChange = viewModel::setDetectAnyPlayer,
          onOpenNotificationAccess = ::openNotificationListenerSettings,
          onOpenSpotifyApp = ::launchSpotifyApp,
          onConnectSpotify = ::startSpotifyConnectAuth,
          onDisconnectSpotify = viewModel::disconnectSpotify,
        )
      }
    }
  }

  override fun onNewIntent(intent: Intent) {
    super.onNewIntent(intent)
    setIntent(intent)
    intent.data?.let { viewModel.handleAuthRedirect(it) }
  }

  override fun onResume() {
    super.onResume()
    viewModel.onResumeRefresh()
  }

  private fun openNotificationListenerSettings() {
    val intent =
      Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    startActivity(intent)
  }

  private fun launchSpotifyApp() {
    val launchIntent =
      packageManager.getLaunchIntentForPackage("com.spotify.music")
        ?: packageManager.getLaunchIntentForPackage("com.spotify.lite")
    if (launchIntent != null) {
      startActivity(launchIntent)
    } else {
      val storeIntent =
        Intent(
          Intent.ACTION_VIEW,
          Uri.parse("https://play.google.com/store/apps/details?id=com.spotify.music"),
        )
      runCatching { startActivity(storeIntent) }
    }
  }

  private fun startSpotifyConnectAuth() {
    lifecycleScope.launch {
      val authUri = viewModel.buildSpotifyAuthUri() ?: return@launch
      val intent = Intent(Intent.ACTION_VIEW, authUri)
      runCatching { startActivity(intent) }
    }
  }
}
