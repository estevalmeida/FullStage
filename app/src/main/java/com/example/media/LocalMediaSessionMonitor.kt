package com.example.media

import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import com.example.model.NowPlayingTrack
import com.example.model.PlaybackSource
import com.example.model.RepeatMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class LocalMediaSessionMonitor(private val context: Context) {

  private val appContext = context.applicationContext
  private val sessionManager =
    appContext.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
  private val mainHandler = Handler(Looper.getMainLooper())

  private var detectAnyPlayer: Boolean = true
  private var isObserving: Boolean = false
  private var activeController: MediaController? = null

  private val _hasAccess = MutableStateFlow(NowPlayingNotificationListener.isEnabled(appContext))
  val hasAccess: StateFlow<Boolean> = _hasAccess.asStateFlow()

  private val _localTrack = MutableStateFlow<NowPlayingTrack?>(null)
  val localTrack: StateFlow<NowPlayingTrack?> = _localTrack.asStateFlow()

  private val controllerCallback =
    object : MediaController.Callback() {
      override fun onMetadataChanged(metadata: MediaMetadata?) {
        emitFromController(activeController)
      }

      override fun onPlaybackStateChanged(state: PlaybackState?) {
        emitFromController(activeController)
      }

      override fun onSessionDestroyed() {
        refreshSessions()
      }
    }

  private val sessionsChangedListener =
    MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
      selectBestController(controllers.orEmpty())
    }

  fun setDetectAnyPlayer(enabled: Boolean) {
    if (detectAnyPlayer != enabled) {
      detectAnyPlayer = enabled
      refreshSessions()
    }
  }

  fun refreshPermissionAndSessions() {
    val enabled = NowPlayingNotificationListener.isEnabled(appContext)
    _hasAccess.value = enabled
    if (enabled) {
      startObservingIfNeeded()
      refreshSessions()
    } else {
      stopObserving()
      _localTrack.value = null
    }
  }

  private fun startObservingIfNeeded() {
    if (isObserving) return
    try {
      sessionManager.addOnActiveSessionsChangedListener(
        sessionsChangedListener,
        NowPlayingNotificationListener.componentName(appContext),
        mainHandler,
      )
      isObserving = true
    } catch (_: SecurityException) {
      _hasAccess.value = false
      isObserving = false
    }
  }

  fun stopObserving() {
    if (isObserving) {
      runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsChangedListener) }
      isObserving = false
    }
    detachCurrentController()
  }

  private fun refreshSessions() {
    if (!NowPlayingNotificationListener.isEnabled(appContext)) {
      _hasAccess.value = false
      detachCurrentController()
      _localTrack.value = null
      return
    }
    _hasAccess.value = true
    try {
      val controllers =
        sessionManager.getActiveSessions(NowPlayingNotificationListener.componentName(appContext))
      selectBestController(controllers)
    } catch (_: SecurityException) {
      _hasAccess.value = false
      detachCurrentController()
      _localTrack.value = null
    }
  }

  private fun selectBestController(controllers: List<MediaController>) {
    val spotifyPackages = setOf("com.spotify.music", "com.spotify.lite")
    val spotifyController =
      controllers
        .filter { it.packageName in spotifyPackages }
        .maxByOrNull { controllerPriority(it) }

    val chosen =
      spotifyController
        ?: if (detectAnyPlayer) {
          controllers.maxByOrNull { controllerPriority(it) }
        } else {
          null
        }

    if (chosen?.sessionToken != activeController?.sessionToken) {
      detachCurrentController()
      activeController = chosen
      chosen?.registerCallback(controllerCallback, mainHandler)
    }
    emitFromController(chosen)
  }

  private fun controllerPriority(controller: MediaController): Int {
    val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
    val hasTitle = !controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE).isNullOrBlank()
    return (if (isPlaying) 10 else 0) + (if (hasTitle) 2 else 0)
  }

  private fun detachCurrentController() {
    activeController?.let { runCatching { it.unregisterCallback(controllerCallback) } }
    activeController = null
  }

  private fun emitFromController(controller: MediaController?) {
    if (controller == null) {
      _localTrack.value = null
      return
    }
    val metadata = controller.metadata
    val playbackState = controller.playbackState
    val title =
      metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        ?: metadata?.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
    if (metadata == null || title.isNullOrBlank()) {
      _localTrack.value = null
      return
    }

    val artist =
      metadata.getString(MediaMetadata.METADATA_KEY_ARTIST)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
        ?: ""
    val album = metadata.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty()
    val durationMs = metadata.getLong(MediaMetadata.METADATA_KEY_DURATION).coerceAtLeast(0L)

    val bitmap =
      metadata.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
        ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_ART)
        ?: metadata.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)

    val artUri =
      metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
        ?: metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)

    val stateCode = playbackState?.state ?: PlaybackState.STATE_NONE
    val isPlaying =
      stateCode == PlaybackState.STATE_PLAYING || stateCode == PlaybackState.STATE_BUFFERING

    val actions = playbackState?.actions ?: 0L
    val isSpotify =
      controller.packageName == "com.spotify.music" || controller.packageName == "com.spotify.lite"

    val appLabel =
      if (isSpotify) {
        "Spotify"
      } else {
        runCatching {
            val appInfo = appContext.packageManager.getApplicationInfo(controller.packageName, 0)
            appContext.packageManager.getApplicationLabel(appInfo).toString()
          }
          .getOrDefault("Mídia")
      }

    val trackId = "${controller.packageName}:$title:$artist:$album"

    _localTrack.value =
      NowPlayingTrack(
        id = trackId,
        title = title,
        artist = artist,
        album = album,
        contextLabel = album.ifBlank { appLabel },
        deviceName = if (isSpotify) "Spotify • Este dispositivo" else "$appLabel • Este dispositivo",
        albumArtBitmap = bitmap,
        albumArtUrl = artUri,
        durationMs = durationMs,
        positionMs = (playbackState?.position ?: 0L).coerceAtLeast(0L),
        positionUpdatedAtElapsedMs =
          playbackState?.lastPositionUpdateTime?.takeIf { it > 0L }
            ?: SystemClock.elapsedRealtime(),
        playbackSpeed = if (isPlaying) (playbackState?.playbackSpeed ?: 1f).coerceAtLeast(0.5f) else 0f,
        isPlaying = isPlaying,
        isShuffle = false,
        repeatMode = RepeatMode.OFF,
        isLiked = false,
        canSeek = (actions and PlaybackState.ACTION_SEEK_TO) != 0L || durationMs > 0L,
        canSkipNext = (actions and PlaybackState.ACTION_SKIP_TO_NEXT) != 0L || isSpotify,
        canSkipPrevious = (actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS) != 0L || isSpotify,
        source = if (isSpotify) PlaybackSource.LOCAL_SPOTIFY else PlaybackSource.LOCAL_OTHER,
      )
  }

  fun playPause() {
    val controller = activeController ?: return
    val isPlaying = controller.playbackState?.state == PlaybackState.STATE_PLAYING
    if (isPlaying) {
      controller.transportControls.pause()
    } else {
      controller.transportControls.play()
    }
  }

  fun skipNext() {
    activeController?.transportControls?.skipToNext()
  }

  fun skipPrevious() {
    activeController?.transportControls?.skipToPrevious()
  }

  fun seekTo(positionMs: Long) {
    activeController?.transportControls?.seekTo(positionMs.coerceAtLeast(0L))
  }
}
