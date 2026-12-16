package com.example.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.LayoutOrientationMode
import com.example.model.StagePreferences
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.stageDataStore by preferencesDataStore(name = "fullstage_prefs")

data class SpotifyTokenState(
  val accessToken: String = "",
  val refreshToken: String = "",
  val expiresAtEpochMs: Long = 0L,
  val pendingCodeVerifier: String = "",
) {
  val isAuthenticated: Boolean
    get() = accessToken.isNotBlank() || refreshToken.isNotBlank()
}

class StagePreferencesRepository(private val context: Context) {

  private object Keys {
    val KEEP_SCREEN_ON = booleanPreferencesKey("keep_screen_on")
    val AUTO_HIDE_CONTROLS = booleanPreferencesKey("auto_hide_controls")
    val SHOW_CLOCK = booleanPreferencesKey("show_clock")
    val SHOW_VISUALIZER = booleanPreferencesKey("show_visualizer")
    val DETECT_ANY_PLAYER = booleanPreferencesKey("detect_any_player")
    val LAYOUT_MODE = stringPreferencesKey("layout_mode")
    val IMMERSIVE_FULLSCREEN = booleanPreferencesKey("immersive_fullscreen")
    val LIKED_TRACK_IDS = stringSetPreferencesKey("liked_track_ids")

    val SPOTIFY_ACCESS_TOKEN = stringPreferencesKey("spotify_access_token")
    val SPOTIFY_REFRESH_TOKEN = stringPreferencesKey("spotify_refresh_token")
    val SPOTIFY_EXPIRES_AT = longPreferencesKey("spotify_expires_at")
    val SPOTIFY_CODE_VERIFIER = stringPreferencesKey("spotify_code_verifier")
  }

  val preferencesFlow: Flow<StagePreferences> =
    context.stageDataStore.data.map { prefs ->
      val layoutName = prefs[Keys.LAYOUT_MODE] ?: LayoutOrientationMode.AUTO.name
      val layoutMode =
        LayoutOrientationMode.entries.firstOrNull { it.name == layoutName }
          ?: LayoutOrientationMode.AUTO

      StagePreferences(
        keepScreenOn = prefs[Keys.KEEP_SCREEN_ON] ?: true,
        autoHideControls = prefs[Keys.AUTO_HIDE_CONTROLS] ?: true,
        showClock = prefs[Keys.SHOW_CLOCK] ?: true,
        showVisualizer = prefs[Keys.SHOW_VISUALIZER] ?: true,
        detectAnyPlayer = prefs[Keys.DETECT_ANY_PLAYER] ?: true,
        layoutMode = layoutMode,
        immersiveFullscreen = prefs[Keys.IMMERSIVE_FULLSCREEN] ?: true,
      )
    }

  val likedTrackIdsFlow: Flow<Set<String>> =
    context.stageDataStore.data.map { prefs -> prefs[Keys.LIKED_TRACK_IDS] ?: emptySet() }

  val spotifyTokenFlow: Flow<SpotifyTokenState> =
    context.stageDataStore.data.map { prefs ->
      SpotifyTokenState(
        accessToken = prefs[Keys.SPOTIFY_ACCESS_TOKEN] ?: "",
        refreshToken = prefs[Keys.SPOTIFY_REFRESH_TOKEN] ?: "",
        expiresAtEpochMs = prefs[Keys.SPOTIFY_EXPIRES_AT] ?: 0L,
        pendingCodeVerifier = prefs[Keys.SPOTIFY_CODE_VERIFIER] ?: "",
      )
    }

  suspend fun updatePreferences(transform: (StagePreferences) -> StagePreferences) {
    val current = preferencesFlow.first()
    val updated = transform(current)
    context.stageDataStore.edit { prefs ->
      prefs[Keys.KEEP_SCREEN_ON] = updated.keepScreenOn
      prefs[Keys.AUTO_HIDE_CONTROLS] = updated.autoHideControls
      prefs[Keys.SHOW_CLOCK] = updated.showClock
      prefs[Keys.SHOW_VISUALIZER] = updated.showVisualizer
      prefs[Keys.DETECT_ANY_PLAYER] = updated.detectAnyPlayer
      prefs[Keys.LAYOUT_MODE] = updated.layoutMode.name
      prefs[Keys.IMMERSIVE_FULLSCREEN] = updated.immersiveFullscreen
    }
  }

  suspend fun toggleLocalLike(trackId: String): Boolean {
    var nowLiked = false
    context.stageDataStore.edit { prefs ->
      val current = prefs[Keys.LIKED_TRACK_IDS]?.toMutableSet() ?: mutableSetOf()
      nowLiked =
        if (current.contains(trackId)) {
          current.remove(trackId)
          false
        } else {
          current.add(trackId)
          true
        }
      prefs[Keys.LIKED_TRACK_IDS] = current
    }
    return nowLiked
  }

  suspend fun savePendingCodeVerifier(verifier: String) {
    context.stageDataStore.edit { prefs -> prefs[Keys.SPOTIFY_CODE_VERIFIER] = verifier }
  }

  suspend fun saveSpotifyTokens(
    accessToken: String,
    refreshToken: String,
    expiresInSeconds: Long,
  ) {
    val expiresAt = System.currentTimeMillis() + (expiresInSeconds - 60L).coerceAtLeast(30L) * 1000L
    context.stageDataStore.edit { prefs ->
      prefs[Keys.SPOTIFY_ACCESS_TOKEN] = accessToken
      if (refreshToken.isNotBlank()) {
        prefs[Keys.SPOTIFY_REFRESH_TOKEN] = refreshToken
      }
      prefs[Keys.SPOTIFY_EXPIRES_AT] = expiresAt
      prefs[Keys.SPOTIFY_CODE_VERIFIER] = ""
    }
  }

  suspend fun clearSpotifyTokens() {
    context.stageDataStore.edit { prefs ->
      prefs.remove(Keys.SPOTIFY_ACCESS_TOKEN)
      prefs.remove(Keys.SPOTIFY_REFRESH_TOKEN)
      prefs.remove(Keys.SPOTIFY_EXPIRES_AT)
      prefs.remove(Keys.SPOTIFY_CODE_VERIFIER)
    }
  }
}
