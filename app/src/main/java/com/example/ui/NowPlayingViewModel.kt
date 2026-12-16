package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.net.Uri
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import coil.ImageLoader
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.example.data.SpotifyConnectRepository
import com.example.data.StagePreferencesRepository
import com.example.media.DeviceVolumeController
import com.example.media.LocalMediaSessionMonitor
import com.example.media.NowPlayingNotificationListener
import com.example.model.DynamicPaletteColors
import com.example.model.LayoutOrientationMode
import com.example.model.NowPlayingTrack
import com.example.model.PlaybackSource
import com.example.model.QueueTrack
import com.example.model.RepeatMode
import com.example.model.StagePreferences
import com.example.util.AlbumColorExtractor
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class NowPlayingUiState(
  val track: NowPlayingTrack? = null,
  val queue: List<QueueTrack> = emptyList(),
  val palette: DynamicPaletteColors = DynamicPaletteColors(),
  val livePositionMs: Long = 0L,
  val volumeFraction: Float = 0.5f,
  val hasNotificationAccess: Boolean = false,
  val isSpotifyConnectConfigured: Boolean = false,
  val isSpotifyConnectAuthenticated: Boolean = false,
  val preferences: StagePreferences = StagePreferences(),
)

class NowPlayingViewModel(application: Application) : AndroidViewModel(application) {

  private val preferencesRepository = StagePreferencesRepository(application)
  private val spotifyConnectRepository = SpotifyConnectRepository(preferencesRepository)
  private val localMediaMonitor = LocalMediaSessionMonitor(application)
  private val volumeController = DeviceVolumeController(application)
  private val imageLoader = ImageLoader(application)

  private val _connectTrack = MutableStateFlow<NowPlayingTrack?>(null)
  private val _queueTracks = MutableStateFlow<List<QueueTrack>>(emptyList())
  private val _palette = MutableStateFlow(DynamicPaletteColors())
  private val _livePositionMs = MutableStateFlow(0L)
  private val _authError = MutableStateFlow<String?>(null)

  private val activeTrackFlow =
    combine(
      localMediaMonitor.localTrack,
      _connectTrack,
      preferencesRepository.likedTrackIdsFlow,
    ) { local, connect, likedIds ->
      val chosen =
        when {
          connect != null && connect.isPlaying -> connect
          local != null && local.source == PlaybackSource.LOCAL_SPOTIFY -> local
          connect != null -> connect
          else -> local
        }
      chosen?.let { t ->
        if (t.source == PlaybackSource.SPOTIFY_CONNECT) {
          t
        } else {
          t.copy(isLiked = likedIds.contains(t.id))
        }
      }
    }

  private val baseStatusFlow =
    combine(
      localMediaMonitor.hasAccess,
      NowPlayingNotificationListener.listenerConnected,
      preferencesRepository.preferencesFlow,
      preferencesRepository.spotifyTokenFlow,
      volumeController.volumeFraction,
    ) { hasAccess, listenerConnected, prefs, tokenState, volume ->
      BaseStatus(
        hasAccess = hasAccess || listenerConnected,
        prefs = prefs,
        isSpotifyAuthenticated = tokenState.isAuthenticated,
        volume = volume,
      )
    }

  val uiState: StateFlow<NowPlayingUiState> =
    combine(
        activeTrackFlow,
        _queueTracks,
        _palette,
        _livePositionMs,
        baseStatusFlow,
      ) { track, queue, palette, livePos, base ->
        NowPlayingUiState(
          track = track,
          queue = queue,
          palette = palette,
          livePositionMs = livePos,
          volumeFraction = base.volume,
          hasNotificationAccess = base.hasAccess,
          isSpotifyConnectConfigured = spotifyConnectRepository.isSpotifyConnectConfigured(),
          isSpotifyConnectAuthenticated = base.isSpotifyAuthenticated,
          preferences = base.prefs,
        )
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue =
          NowPlayingUiState(
            isSpotifyConnectConfigured = spotifyConnectRepository.isSpotifyConnectConfigured()
          ),
      )

  init {
    volumeController.start()
    localMediaMonitor.refreshPermissionAndSessions()

    viewModelScope.launch {
      preferencesRepository.preferencesFlow
        .map { it.detectAnyPlayer }
        .distinctUntilChanged()
        .collect { detectAny -> localMediaMonitor.setDetectAnyPlayer(detectAny) }
    }

    // Extract dynamic album colors whenever track or artwork changes
    viewModelScope.launch {
      activeTrackFlow
        .map { track ->
          Triple(track?.id, track?.albumArtBitmap, track?.albumArtUrl)
        }
        .distinctUntilChanged { old, new -> old.first == new.first && old.third == new.third && (old.second != null) == (new.second != null) }
        .collect { (_, bitmap, url) ->
          when {
            bitmap != null -> {
              _palette.value = AlbumColorExtractor.extractPalette(bitmap)
            }
            !url.isNullOrBlank() -> {
              val loaded = loadBitmapFromUrl(url)
              if (loaded != null) {
                _palette.value = AlbumColorExtractor.extractPalette(loaded)
              }
            }
            else -> {
              _palette.value = DynamicPaletteColors()
            }
          }
        }
    }

    // Smooth real-time position ticker
    viewModelScope.launch {
      activeTrackFlow.collect { track ->
        if (track == null) {
          _livePositionMs.value = 0L
        } else {
          _livePositionMs.value = computeCurrentPosition(track)
        }
      }
    }

    viewModelScope.launch {
      while (isActive) {
        val current = uiState.value.track
        if (current != null && current.isPlaying) {
          _livePositionMs.value = computeCurrentPosition(current)
          delay(200L)
        } else {
          delay(450L)
        }
      }
    }

    // Poll Spotify Connect Web API when authenticated
    viewModelScope.launch {
      preferencesRepository.spotifyTokenFlow
        .map { it.isAuthenticated }
        .distinctUntilChanged()
        .collect { authenticated ->
          if (!authenticated) {
            _connectTrack.value = null
            _queueTracks.value = emptyList()
          } else {
            while (isActive) {
              refreshSpotifyConnectSnapshot()
              delay(2000L)
            }
          }
        }
    }
  }

  private fun computeCurrentPosition(track: NowPlayingTrack): Long {
    if (!track.isPlaying || track.playbackSpeed <= 0f) {
      return track.positionMs.coerceIn(0L, track.durationMs.coerceAtLeast(track.positionMs))
    }
    val elapsedSinceUpdate =
      (SystemClock.elapsedRealtime() - track.positionUpdatedAtElapsedMs).coerceAtLeast(0L)
    val extrapolated = track.positionMs + (elapsedSinceUpdate * track.playbackSpeed).toLong()
    return if (track.durationMs > 0L) {
      extrapolated.coerceIn(0L, track.durationMs)
    } else {
      extrapolated.coerceAtLeast(0L)
    }
  }

  private suspend fun loadBitmapFromUrl(url: String): Bitmap? {
    return try {
      val request =
        ImageRequest.Builder(getApplication())
          .data(url)
          .allowHardware(false)
          .size(160)
          .build()
      val result = imageLoader.execute(request)
      if (result is SuccessResult) {
        (result.drawable as? BitmapDrawable)?.bitmap
      } else {
        null
      }
    } catch (_: Exception) {
      null
    }
  }

  private suspend fun refreshSpotifyConnectSnapshot() {
    val snapshot = spotifyConnectRepository.fetchPlaybackSnapshot() ?: return
    _connectTrack.value = snapshot.track
    _queueTracks.value = snapshot.queue
  }

  fun onResumeRefresh() {
    localMediaMonitor.refreshPermissionAndSessions()
    if (uiState.value.isSpotifyConnectAuthenticated) {
      viewModelScope.launch { refreshSpotifyConnectSnapshot() }
    }
  }

  fun playPause() {
    val track = uiState.value.track ?: return
    if (track.source == PlaybackSource.SPOTIFY_CONNECT) {
      viewModelScope.launch {
        spotifyConnectRepository.togglePlayPause(track.isPlaying)
        delay(250L)
        refreshSpotifyConnectSnapshot()
      }
    } else {
      localMediaMonitor.playPause()
    }
  }

  fun skipNext() {
    val track = uiState.value.track ?: return
    if (track.source == PlaybackSource.SPOTIFY_CONNECT) {
      viewModelScope.launch {
        spotifyConnectRepository.nextTrack()
        delay(350L)
        refreshSpotifyConnectSnapshot()
      }
    } else {
      localMediaMonitor.skipNext()
    }
  }

  fun skipPrevious() {
    val track = uiState.value.track ?: return
    if (track.source == PlaybackSource.SPOTIFY_CONNECT) {
      viewModelScope.launch {
        spotifyConnectRepository.previousTrack()
        delay(350L)
        refreshSpotifyConnectSnapshot()
      }
    } else {
      localMediaMonitor.skipPrevious()
    }
  }

  fun seekTo(positionMs: Long) {
    val track = uiState.value.track ?: return
    _livePositionMs.value = positionMs
    if (track.source == PlaybackSource.SPOTIFY_CONNECT) {
      viewModelScope.launch {
        spotifyConnectRepository.seekTo(positionMs)
        delay(250L)
        refreshSpotifyConnectSnapshot()
      }
    } else {
      localMediaMonitor.seekTo(positionMs)
    }
  }

  fun toggleShuffle() {
    val track = uiState.value.track ?: return
    if (track.source == PlaybackSource.SPOTIFY_CONNECT) {
      viewModelScope.launch {
        spotifyConnectRepository.setShuffle(!track.isShuffle)
        delay(250L)
        refreshSpotifyConnectSnapshot()
      }
    }
  }

  fun cycleRepeat() {
    val track = uiState.value.track ?: return
    if (track.source == PlaybackSource.SPOTIFY_CONNECT) {
      val nextMode =
        when (track.repeatMode) {
          RepeatMode.OFF -> RepeatMode.CONTEXT
          RepeatMode.CONTEXT -> RepeatMode.TRACK
          RepeatMode.TRACK -> RepeatMode.OFF
        }
      viewModelScope.launch {
        spotifyConnectRepository.setRepeat(nextMode)
        delay(250L)
        refreshSpotifyConnectSnapshot()
      }
    }
  }

  fun toggleLike() {
    val track = uiState.value.track ?: return
    viewModelScope.launch {
      if (track.source == PlaybackSource.SPOTIFY_CONNECT) {
        spotifyConnectRepository.setTrackSaved(track.id, !track.isLiked)
        delay(250L)
        refreshSpotifyConnectSnapshot()
      } else {
        preferencesRepository.toggleLocalLike(track.id)
      }
    }
  }

  fun setVolume(fraction: Float) {
    volumeController.setVolumeFraction(fraction)
  }

  fun toggleMute() {
    volumeController.toggleMute()
  }

  fun setKeepScreenOn(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.updatePreferences { it.copy(keepScreenOn = enabled) }
    }
  }

  fun setAutoHideControls(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.updatePreferences { it.copy(autoHideControls = enabled) }
    }
  }

  fun setShowClock(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.updatePreferences { it.copy(showClock = enabled) }
    }
  }

  fun setShowVisualizer(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.updatePreferences { it.copy(showVisualizer = enabled) }
    }
  }

  fun setDetectAnyPlayer(enabled: Boolean) {
    viewModelScope.launch {
      preferencesRepository.updatePreferences { it.copy(detectAnyPlayer = enabled) }
    }
  }

  fun setLayoutMode(mode: LayoutOrientationMode) {
    viewModelScope.launch {
      preferencesRepository.updatePreferences { it.copy(layoutMode = mode) }
    }
  }

  fun cycleLayoutMode() {
    val current = uiState.value.preferences.layoutMode
    val next =
      when (current) {
        LayoutOrientationMode.AUTO -> LayoutOrientationMode.LANDSCAPE_PC
        LayoutOrientationMode.LANDSCAPE_PC -> LayoutOrientationMode.PORTRAIT
        LayoutOrientationMode.PORTRAIT -> LayoutOrientationMode.AUTO
      }
    setLayoutMode(next)
  }

  fun toggleImmersiveFullscreen() {
    val current = uiState.value.preferences.immersiveFullscreen
    viewModelScope.launch {
      preferencesRepository.updatePreferences { it.copy(immersiveFullscreen = !current) }
    }
  }

  suspend fun buildSpotifyAuthUri(): Uri? = spotifyConnectRepository.createAuthorizeUri()

  fun handleAuthRedirect(uri: Uri) {
    if (uri.scheme == "fullstage" && uri.host == "callback") {
      viewModelScope.launch {
        val success = spotifyConnectRepository.handleAuthCallback(uri)
        if (success) {
          refreshSpotifyConnectSnapshot()
        } else {
          _authError.value = "Auth failed"
        }
      }
    }
  }

  fun disconnectSpotify() {
    viewModelScope.launch {
      spotifyConnectRepository.disconnect()
      _connectTrack.value = null
      _queueTracks.value = emptyList()
    }
  }

  override fun onCleared() {
    super.onCleared()
    localMediaMonitor.stopObserving()
    volumeController.stop()
  }

  private data class BaseStatus(
    val hasAccess: Boolean,
    val prefs: StagePreferences,
    val isSpotifyAuthenticated: Boolean,
    val volume: Float,
  )
}
