package com.example.data

import android.net.Uri
import android.os.SystemClock
import android.util.Base64
import com.example.BuildConfig
import com.example.model.NowPlayingTrack
import com.example.model.PlaybackSource
import com.example.model.QueueTrack
import com.example.model.RepeatMode
import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import java.security.MessageDigest
import java.security.SecureRandom
import kotlinx.coroutines.flow.first
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Response
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.DELETE
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Query

@JsonClass(generateAdapter = true)
data class SpotifyTokenResponse(
  @Json(name = "access_token") val accessToken: String,
  @Json(name = "refresh_token") val refreshToken: String? = null,
  @Json(name = "expires_in") val expiresIn: Long = 3600L,
)

@JsonClass(generateAdapter = true)
data class SpotifyPlaybackResponse(
  @Json(name = "device") val device: SpotifyDeviceDto? = null,
  @Json(name = "shuffle_state") val shuffleState: Boolean = false,
  @Json(name = "repeat_state") val repeatState: String = "off",
  @Json(name = "progress_ms") val progressMs: Long = 0L,
  @Json(name = "is_playing") val isPlaying: Boolean = false,
  @Json(name = "item") val item: SpotifyTrackDto? = null,
  @Json(name = "context") val context: SpotifyContextDto? = null,
)

@JsonClass(generateAdapter = true)
data class SpotifyDeviceDto(
  @Json(name = "name") val name: String? = null,
  @Json(name = "type") val type: String? = null,
  @Json(name = "volume_percent") val volumePercent: Int? = null,
)

@JsonClass(generateAdapter = true)
data class SpotifyContextDto(
  @Json(name = "type") val type: String? = null,
  @Json(name = "uri") val uri: String? = null,
)

@JsonClass(generateAdapter = true)
data class SpotifyTrackDto(
  @Json(name = "id") val id: String? = null,
  @Json(name = "name") val name: String? = null,
  @Json(name = "duration_ms") val durationMs: Long = 0L,
  @Json(name = "artists") val artists: List<SpotifyArtistDto> = emptyList(),
  @Json(name = "album") val album: SpotifyAlbumDto? = null,
)

@JsonClass(generateAdapter = true)
data class SpotifyArtistDto(@Json(name = "name") val name: String = "")

@JsonClass(generateAdapter = true)
data class SpotifyAlbumDto(
  @Json(name = "name") val name: String = "",
  @Json(name = "images") val images: List<SpotifyImageDto> = emptyList(),
)

@JsonClass(generateAdapter = true)
data class SpotifyImageDto(
  @Json(name = "url") val url: String = "",
  @Json(name = "width") val width: Int? = null,
)

@JsonClass(generateAdapter = true)
data class SpotifyQueueResponse(
  @Json(name = "currently_playing") val currentlyPlaying: SpotifyTrackDto? = null,
  @Json(name = "queue") val queue: List<SpotifyTrackDto> = emptyList(),
)

interface SpotifyAccountsApi {
  @FormUrlEncoded
  @POST("api/token")
  suspend fun exchangeCode(
    @Field("client_id") clientId: String,
    @Field("grant_type") grantType: String = "authorization_code",
    @Field("code") code: String,
    @Field("redirect_uri") redirectUri: String,
    @Field("code_verifier") codeVerifier: String,
  ): Response<SpotifyTokenResponse>

  @FormUrlEncoded
  @POST("api/token")
  suspend fun refreshToken(
    @Field("client_id") clientId: String,
    @Field("grant_type") grantType: String = "refresh_token",
    @Field("refresh_token") refreshToken: String,
  ): Response<SpotifyTokenResponse>
}

interface SpotifyWebApi {
  @GET("v1/me/player")
  suspend fun getPlaybackState(
    @Header("Authorization") auth: String
  ): Response<SpotifyPlaybackResponse>

  @GET("v1/me/player/queue")
  suspend fun getQueue(@Header("Authorization") auth: String): Response<SpotifyQueueResponse>

  @GET("v1/me/tracks/contains")
  suspend fun checkSavedTracks(
    @Header("Authorization") auth: String,
    @Query("ids") ids: String,
  ): Response<List<Boolean>>

  @PUT("v1/me/tracks")
  suspend fun saveTrack(
    @Header("Authorization") auth: String,
    @Query("ids") ids: String,
  ): Response<Unit>

  @DELETE("v1/me/tracks")
  suspend fun removeTrack(
    @Header("Authorization") auth: String,
    @Query("ids") ids: String,
  ): Response<Unit>

  @PUT("v1/me/player/play")
  suspend fun play(@Header("Authorization") auth: String): Response<Unit>

  @PUT("v1/me/player/pause")
  suspend fun pause(@Header("Authorization") auth: String): Response<Unit>

  @POST("v1/me/player/next")
  suspend fun next(@Header("Authorization") auth: String): Response<Unit>

  @POST("v1/me/player/previous")
  suspend fun previous(@Header("Authorization") auth: String): Response<Unit>

  @PUT("v1/me/player/seek")
  suspend fun seek(
    @Header("Authorization") auth: String,
    @Query("position_ms") positionMs: Long,
  ): Response<Unit>

  @PUT("v1/me/player/shuffle")
  suspend fun setShuffle(
    @Header("Authorization") auth: String,
    @Query("state") state: Boolean,
  ): Response<Unit>

  @PUT("v1/me/player/repeat")
  suspend fun setRepeat(
    @Header("Authorization") auth: String,
    @Query("state") state: String,
  ): Response<Unit>
}

data class SpotifyConnectSnapshot(
  val track: NowPlayingTrack?,
  val queue: List<QueueTrack>,
)

class SpotifyConnectRepository(private val preferencesRepository: StagePreferencesRepository) {

  companion object {
    const val REDIRECT_URI = "fullstage://callback"
    private const val PLACEHOLDER_CLIENT_ID = "MY_SPOTIFY_CLIENT_ID"
    private const val SCOPES =
      "user-read-playback-state user-modify-playback-state user-read-currently-playing user-library-read user-library-modify"
  }

  private val moshi: Moshi = Moshi.Builder().build()

  private val httpClient: OkHttpClient =
    OkHttpClient.Builder()
      .addInterceptor(
        HttpLoggingInterceptor().apply { level = HttpLoggingInterceptor.Level.BASIC }
      )
      .build()

  private val accountsApi: SpotifyAccountsApi =
    Retrofit.Builder()
      .baseUrl("https://accounts.spotify.com/")
      .client(httpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(SpotifyAccountsApi::class.java)

  private val webApi: SpotifyWebApi =
    Retrofit.Builder()
      .baseUrl("https://api.spotify.com/")
      .client(httpClient)
      .addConverterFactory(MoshiConverterFactory.create(moshi))
      .build()
      .create(SpotifyWebApi::class.java)

  fun configuredClientId(): String? =
    BuildConfig.SPOTIFY_CLIENT_ID.takeIf { it.isNotBlank() && it != PLACEHOLDER_CLIENT_ID }

  fun isSpotifyConnectConfigured(): Boolean = configuredClientId() != null

  suspend fun createAuthorizeUri(): Uri? {
    val clientId = configuredClientId() ?: return null
    val verifier = generateCodeVerifier()
    preferencesRepository.savePendingCodeVerifier(verifier)
    val challenge = generateCodeChallenge(verifier)

    return Uri.Builder()
      .scheme("https")
      .authority("accounts.spotify.com")
      .appendPath("authorize")
      .appendQueryParameter("client_id", clientId)
      .appendQueryParameter("response_type", "code")
      .appendQueryParameter("redirect_uri", REDIRECT_URI)
      .appendQueryParameter("code_challenge_method", "S256")
      .appendQueryParameter("code_challenge", challenge)
      .appendQueryParameter("scope", SCOPES)
      .build()
  }

  suspend fun handleAuthCallback(uri: Uri): Boolean {
    val clientId = configuredClientId() ?: return false
    val code = uri.getQueryParameter("code") ?: return false
    val tokenState = preferencesRepository.spotifyTokenFlow.first()
    val verifier = tokenState.pendingCodeVerifier
    if (verifier.isBlank()) return false

    return try {
      val response =
        accountsApi.exchangeCode(
          clientId = clientId,
          code = code,
          redirectUri = REDIRECT_URI,
          codeVerifier = verifier,
        )
      val body = response.body()
      if (response.isSuccessful && body != null) {
        preferencesRepository.saveSpotifyTokens(
          accessToken = body.accessToken,
          refreshToken = body.refreshToken ?: "",
          expiresInSeconds = body.expiresIn,
        )
        true
      } else {
        false
      }
    } catch (_: Exception) {
      false
    }
  }

  suspend fun disconnect() {
    preferencesRepository.clearSpotifyTokens()
  }

  private suspend fun validAuthHeader(): String? {
    val clientId = configuredClientId() ?: return null
    val state = preferencesRepository.spotifyTokenFlow.first()
    if (!state.isAuthenticated) return null

    if (state.accessToken.isNotBlank() && System.currentTimeMillis() < state.expiresAtEpochMs) {
      return "Bearer ${state.accessToken}"
    }

    if (state.refreshToken.isBlank()) return null

    return try {
      val refreshed =
        accountsApi.refreshToken(clientId = clientId, refreshToken = state.refreshToken)
      val body = refreshed.body()
      if (refreshed.isSuccessful && body != null) {
        preferencesRepository.saveSpotifyTokens(
          accessToken = body.accessToken,
          refreshToken = body.refreshToken ?: state.refreshToken,
          expiresInSeconds = body.expiresIn,
        )
        "Bearer ${body.accessToken}"
      } else {
        null
      }
    } catch (_: Exception) {
      null
    }
  }

  suspend fun fetchPlaybackSnapshot(): SpotifyConnectSnapshot? {
    val auth = validAuthHeader() ?: return null
    return try {
      val playbackResp = webApi.getPlaybackState(auth)
      if (!playbackResp.isSuccessful || playbackResp.code() == 204) {
        return SpotifyConnectSnapshot(track = null, queue = emptyList())
      }
      val dto = playbackResp.body() ?: return SpotifyConnectSnapshot(null, emptyList())
      val item = dto.item ?: return SpotifyConnectSnapshot(null, emptyList())
      val trackId = item.id ?: "${item.name}_${item.album?.name}"

      val isLiked =
        if (!item.id.isNullOrBlank()) {
          runCatching {
              webApi.checkSavedTracks(auth, item.id).body()?.firstOrNull() ?: false
            }
            .getOrDefault(false)
        } else {
          false
        }

      val queueItems =
        runCatching {
            webApi
              .getQueue(auth)
              .body()
              ?.queue
              ?.take(15)
              ?.mapIndexed { index, q ->
                QueueTrack(
                  id = q.id ?: "q_$index",
                  title = q.name.orEmpty(),
                  artist = q.artists.joinToString(", ") { it.name },
                  albumArtUrl = q.album?.images?.firstOrNull()?.url,
                  durationMs = q.durationMs,
                )
              }
              .orEmpty()
          }
          .getOrDefault(emptyList())

      val repeatMode =
        when (dto.repeatState.lowercase()) {
          "track" -> RepeatMode.TRACK
          "context" -> RepeatMode.CONTEXT
          else -> RepeatMode.OFF
        }

      val contextType =
        when (dto.context?.type?.lowercase()) {
          "playlist" -> "Playlist"
          "album" -> item.album?.name?.takeIf { it.isNotBlank() } ?: "Álbum"
          "artist" -> "Rádio do Artista"
          else -> item.album?.name?.takeIf { it.isNotBlank() } ?: "Spotify Connect"
        }

      val track =
        NowPlayingTrack(
          id = trackId,
          title = item.name.orEmpty(),
          artist = item.artists.joinToString(", ") { it.name },
          album = item.album?.name.orEmpty(),
          contextLabel = contextType,
          deviceName = dto.device?.name?.takeIf { it.isNotBlank() } ?: "Spotify Connect",
          albumArtBitmap = null,
          albumArtUrl = item.album?.images?.maxByOrNull { it.width ?: 0 }?.url,
          durationMs = item.durationMs,
          positionMs = dto.progressMs,
          positionUpdatedAtElapsedMs = SystemClock.elapsedRealtime(),
          playbackSpeed = if (dto.isPlaying) 1f else 0f,
          isPlaying = dto.isPlaying,
          isShuffle = dto.shuffleState,
          repeatMode = repeatMode,
          isLiked = isLiked,
          canSeek = true,
          canSkipNext = true,
          canSkipPrevious = true,
          source = PlaybackSource.SPOTIFY_CONNECT,
        )

      SpotifyConnectSnapshot(track = track, queue = queueItems)
    } catch (_: Exception) {
      null
    }
  }

  suspend fun togglePlayPause(currentlyPlaying: Boolean) {
    val auth = validAuthHeader() ?: return
    runCatching { if (currentlyPlaying) webApi.pause(auth) else webApi.play(auth) }
  }

  suspend fun nextTrack() {
    val auth = validAuthHeader() ?: return
    runCatching { webApi.next(auth) }
  }

  suspend fun previousTrack() {
    val auth = validAuthHeader() ?: return
    runCatching { webApi.previous(auth) }
  }

  suspend fun seekTo(positionMs: Long) {
    val auth = validAuthHeader() ?: return
    runCatching { webApi.seek(auth, positionMs) }
  }

  suspend fun setShuffle(enabled: Boolean) {
    val auth = validAuthHeader() ?: return
    runCatching { webApi.setShuffle(auth, enabled) }
  }

  suspend fun setRepeat(mode: RepeatMode) {
    val auth = validAuthHeader() ?: return
    val apiMode =
      when (mode) {
        RepeatMode.OFF -> "off"
        RepeatMode.CONTEXT -> "context"
        RepeatMode.TRACK -> "track"
      }
    runCatching { webApi.setRepeat(auth, apiMode) }
  }

  suspend fun setTrackSaved(trackId: String, saved: Boolean) {
    val auth = validAuthHeader() ?: return
    runCatching {
      if (saved) webApi.saveTrack(auth, trackId) else webApi.removeTrack(auth, trackId)
    }
  }

  private fun generateCodeVerifier(): String {
    val bytes = ByteArray(64)
    SecureRandom().nextBytes(bytes)
    return Base64.encodeToString(bytes, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
  }

  private fun generateCodeChallenge(verifier: String): String {
    val digest = MessageDigest.getInstance("SHA-256").digest(verifier.toByteArray(Charsets.US_ASCII))
    return Base64.encodeToString(digest, Base64.URL_SAFE or Base64.NO_WRAP or Base64.NO_PADDING)
  }
}
