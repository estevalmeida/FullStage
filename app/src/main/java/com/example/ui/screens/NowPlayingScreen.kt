package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Fullscreen
import androidx.compose.material.icons.rounded.FullscreenExit
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.StayCurrentPortrait
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.DynamicPaletteColors
import com.example.model.LayoutOrientationMode
import com.example.model.NowPlayingTrack
import com.example.ui.NowPlayingUiState
import com.example.ui.components.AudioVisualizerBars
import com.example.ui.components.FullscreenBackground
import com.example.ui.components.StageQueueSheet
import com.example.ui.components.StageSettingsSheet
import com.example.ui.components.TransportControlsDock
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun NowPlayingScreen(
  uiState: NowPlayingUiState,
  onPlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onToggleLike: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleMute: () -> Unit,
  onCycleLayoutMode: () -> Unit,
  onLayoutModeChange: (LayoutOrientationMode) -> Unit,
  onToggleFullscreen: () -> Unit,
  onKeepScreenOnChange: (Boolean) -> Unit,
  onAutoHideChange: (Boolean) -> Unit,
  onShowClockChange: (Boolean) -> Unit,
  onShowVisualizerChange: (Boolean) -> Unit,
  onDetectAnyPlayerChange: (Boolean) -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onOpenSpotifyApp: () -> Unit,
  onConnectSpotify: () -> Unit,
  onDisconnectSpotify: () -> Unit,
) {
  var showSettingsSheet by remember { mutableStateOf(false) }
  var showQueueSheet by remember { mutableStateOf(false) }

  var controlsVisible by remember { mutableStateOf(true) }
  var interactionNonce by remember { mutableIntStateOf(0) }

  val track = uiState.track
  val prefs = uiState.preferences

  // Auto-hide HUD after inactivity when playing, just like Spotify Desktop Fullscreen
  LaunchedEffect(
    track?.id,
    track?.isPlaying,
    prefs.autoHideControls,
    interactionNonce,
    showSettingsSheet,
    showQueueSheet,
  ) {
    if (
      track == null ||
        !track.isPlaying ||
        !prefs.autoHideControls ||
        showSettingsSheet ||
        showQueueSheet
    ) {
      controlsVisible = true
    } else {
      controlsVisible = true
      delay(4500L)
      controlsVisible = false
    }
  }

  val registerInteraction: () -> Unit = {
    controlsVisible = true
    interactionNonce++
  }

  var currentClockText by remember { mutableStateOf(formatCurrentTime()) }
  LaunchedEffect(prefs.showClock) {
    if (prefs.showClock) {
      while (true) {
        currentClockText = formatCurrentTime()
        delay(15_000L)
      }
    }
  }

  Box(
    modifier =
      Modifier.fillMaxSize().clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
      ) {
        if (track != null && prefs.autoHideControls && track.isPlaying) {
          controlsVisible = !controlsVisible
          if (controlsVisible) interactionNonce++
        } else {
          registerInteraction()
        }
      }
  ) {
    FullscreenBackground(palette = uiState.palette)

    if (track == null) {
      EmptyStageView(
        hasNotificationAccess = uiState.hasNotificationAccess,
        isSpotifyConnectConfigured = uiState.isSpotifyConnectConfigured,
        isSpotifyConnectAuthenticated = uiState.isSpotifyConnectAuthenticated,
        showClock = prefs.showClock,
        clockText = currentClockText,
        layoutMode = prefs.layoutMode,
        immersiveFullscreen = prefs.immersiveFullscreen,
        onOpenNotificationAccess = onOpenNotificationAccess,
        onOpenSpotifyApp = onOpenSpotifyApp,
        onConnectSpotify = onConnectSpotify,
        onCycleLayoutMode = onCycleLayoutMode,
        onToggleFullscreen = onToggleFullscreen,
        onOpenSettings = { showSettingsSheet = true },
      )
    } else {
      BoxWithConstraints(
        modifier =
          Modifier.fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 16.dp)
      ) {
        val isWidePcLayout = maxWidth >= 560.dp || maxWidth > maxHeight

        Column(
          modifier = Modifier.fillMaxSize(),
          verticalArrangement = Arrangement.SpaceBetween,
        ) {
          // Top Header Bar (auto-fades on idle)
          AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(450)),
          ) {
            StageTopBar(
              contextLabel = track.contextLabel,
              showClock = prefs.showClock,
              clockText = currentClockText,
              layoutMode = prefs.layoutMode,
              immersiveFullscreen = prefs.immersiveFullscreen,
              onCycleLayoutMode = {
                registerInteraction()
                onCycleLayoutMode()
              },
              onToggleFullscreen = {
                registerInteraction()
                onToggleFullscreen()
              },
              onOpenSettings = {
                registerInteraction()
                showSettingsSheet = true
              },
            )
          }

          // Center Stage: PC Horizontal Widescreen vs Mobile Portrait
          Box(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentAlignment = Alignment.Center,
          ) {
            if (isWidePcLayout) {
              PcLandscapeHeroStage(
                track = track,
                palette = uiState.palette,
                showVisualizer = prefs.showVisualizer,
                onToggleLike = {
                  registerInteraction()
                  onToggleLike()
                },
                modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
              )
            } else {
              MobilePortraitHeroStage(
                track = track,
                palette = uiState.palette,
                showVisualizer = prefs.showVisualizer,
                onToggleLike = {
                  registerInteraction()
                  onToggleLike()
                },
                modifier = Modifier.fillMaxSize().padding(vertical = 12.dp),
              )
            }
          }

          // Bottom Transport Controls Dock (auto-fades on idle)
          AnimatedVisibility(
            visible = controlsVisible,
            enter = fadeIn(tween(260)),
            exit = fadeOut(tween(450)),
          ) {
            TransportControlsDock(
              track = track,
              livePositionMs = uiState.livePositionMs,
              volumeFraction = uiState.volumeFraction,
              isWideLayout = isWidePcLayout,
              onPlayPause = onPlayPause,
              onPrevious = onPrevious,
              onNext = onNext,
              onSeekTo = onSeekTo,
              onToggleShuffle = onToggleShuffle,
              onCycleRepeat = onCycleRepeat,
              onVolumeChange = onVolumeChange,
              onToggleMute = onToggleMute,
              onOpenQueue = { showQueueSheet = true },
              onOpenSettings = { showSettingsSheet = true },
              onUserInteraction = registerInteraction,
            )
          }
        }
      }
    }
  }

  if (showSettingsSheet) {
    StageSettingsSheet(
      preferences = prefs,
      hasNotificationAccess = uiState.hasNotificationAccess,
      isSpotifyConnectConfigured = uiState.isSpotifyConnectConfigured,
      isSpotifyConnectAuthenticated = uiState.isSpotifyConnectAuthenticated,
      onDismiss = { showSettingsSheet = false },
      onKeepScreenOnChange = onKeepScreenOnChange,
      onAutoHideChange = onAutoHideChange,
      onShowClockChange = onShowClockChange,
      onShowVisualizerChange = onShowVisualizerChange,
      onDetectAnyPlayerChange = onDetectAnyPlayerChange,
      onLayoutModeChange = onLayoutModeChange,
      onOpenNotificationAccess = {
        showSettingsSheet = false
        onOpenNotificationAccess()
      },
      onConnectSpotify = {
        showSettingsSheet = false
        onConnectSpotify()
      },
      onDisconnectSpotify = onDisconnectSpotify,
    )
  }

  if (showQueueSheet) {
    StageQueueSheet(queue = uiState.queue, onDismiss = { showQueueSheet = false })
  }
}

@Composable
private fun StageTopBar(
  contextLabel: String,
  showClock: Boolean,
  clockText: String,
  layoutMode: LayoutOrientationMode,
  immersiveFullscreen: Boolean,
  onCycleLayoutMode: () -> Unit,
  onToggleFullscreen: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      modifier = Modifier.weight(1f),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f),
        modifier = Modifier.size(34.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = Icons.Rounded.GraphicEq,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
        }
      }

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = stringResource(R.string.playing_from_label),
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
        )
        Text(
          text = contextLabel,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      if (showClock) {
        Text(
          text = clockText,
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(end = 6.dp),
        )
      }

      IconButton(
        onClick = onCycleLayoutMode,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("orientation_button"),
      ) {
        Icon(
          imageVector =
            when (layoutMode) {
              LayoutOrientationMode.AUTO -> Icons.Rounded.ScreenRotation
              LayoutOrientationMode.LANDSCAPE_PC -> Icons.Rounded.StayCurrentLandscape
              LayoutOrientationMode.PORTRAIT -> Icons.Rounded.StayCurrentPortrait
            },
          contentDescription = stringResource(R.string.cd_orientation),
          tint = MaterialTheme.colorScheme.onBackground,
        )
      }

      IconButton(
        onClick = onToggleFullscreen,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("fullscreen_button"),
      ) {
        Icon(
          imageVector =
            if (immersiveFullscreen) Icons.Rounded.FullscreenExit
            else Icons.Rounded.Fullscreen,
          contentDescription = stringResource(R.string.cd_fullscreen),
          tint = MaterialTheme.colorScheme.onBackground,
        )
      }

      IconButton(
        onClick = onOpenSettings,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("top_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Tune,
          contentDescription = stringResource(R.string.cd_settings),
          tint = MaterialTheme.colorScheme.onBackground,
        )
      }
    }
  }
}

@Composable
private fun PcLandscapeHeroStage(
  track: NowPlayingTrack,
  palette: DynamicPaletteColors,
  showVisualizer: Boolean,
  onToggleLike: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Row(
    modifier = modifier.widthIn(max = 1040.dp),
    verticalAlignment = Alignment.Bottom,
    horizontalArrangement = Arrangement.spacedBy(36.dp),
  ) {
    // Left column: Large crisp square album cover just like PC Spotify Fullscreen
    Box(
      modifier = Modifier.fillMaxHeight().weight(0.45f),
      contentAlignment = Alignment.CenterStart,
    ) {
      AlbumArtworkCard(
        track = track,
        palette = palette,
        modifier = Modifier.fillMaxHeight(0.88f).widthIn(max = 360.dp).aspectRatio(1f),
      )
    }

    // Right column: Bottom-aligned large track title, artist, album, and heart
    Column(
      modifier = Modifier.weight(0.55f).padding(bottom = 18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      if (showVisualizer) {
        AudioVisualizerBars(
          isPlaying = track.isPlaying,
          barColor = MaterialTheme.colorScheme.primary,
          maxHeight = 16.dp,
        )
      }

      Text(
        text = track.title,
        style = MaterialTheme.typography.displayLarge,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
      )

      Text(
        text = track.artist.ifBlank { track.album },
        style = MaterialTheme.typography.headlineMedium,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
      )

      Row(
        modifier = Modifier.padding(top = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        LikeHeartButton(isLiked = track.isLiked, onClick = onToggleLike)

        if (track.album.isNotBlank() && track.album != track.title) {
          Surface(
            shape = RoundedCornerShape(50),
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f),
          ) {
            Text(
              text = track.album,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
            )
          }
        }
      }
    }
  }
}

@Composable
private fun MobilePortraitHeroStage(
  track: NowPlayingTrack,
  palette: DynamicPaletteColors,
  showVisualizer: Boolean,
  onToggleLike: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.widthIn(max = 460.dp).fillMaxSize(),
    verticalArrangement = Arrangement.SpaceEvenly,
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    AlbumArtworkCard(
      track = track,
      palette = palette,
      modifier =
        Modifier.fillMaxWidth(0.92f).widthIn(max = 360.dp).weight(1f, fill = false).aspectRatio(1f),
    )

    Spacer(modifier = Modifier.height(16.dp))

    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f).padding(end = 12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        if (showVisualizer) {
          AudioVisualizerBars(
            isPlaying = track.isPlaying,
            barColor = MaterialTheme.colorScheme.primary,
            maxHeight = 14.dp,
            modifier = Modifier.padding(bottom = 4.dp),
          )
        }

        Text(
          text = track.title,
          style = MaterialTheme.typography.displaySmall,
          color = MaterialTheme.colorScheme.onBackground,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
        )

        Text(
          text = track.artist.ifBlank { track.album },
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Normal,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.basicMarquee(iterations = Int.MAX_VALUE),
        )
      }

      LikeHeartButton(isLiked = track.isLiked, onClick = onToggleLike)
    }
  }
}

@Composable
private fun AlbumArtworkCard(
  track: NowPlayingTrack,
  palette: DynamicPaletteColors,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(12.dp)
  Surface(
    shape = shape,
    color = MaterialTheme.colorScheme.surfaceVariant,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)),
    modifier =
      modifier.shadow(
        elevation = 28.dp,
        shape = shape,
        ambientColor = palette.primaryGlow,
        spotColor = palette.primaryGlow,
      ),
  ) {
    when {
      track.albumArtBitmap != null -> {
        Image(
          bitmap = track.albumArtBitmap.asImageBitmap(),
          contentDescription = stringResource(R.string.cd_album_art),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(shape),
        )
      }
      !track.albumArtUrl.isNullOrBlank() -> {
        AsyncImage(
          model = track.albumArtUrl,
          contentDescription = stringResource(R.string.cd_album_art),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(shape),
        )
      }
      else -> {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
          Icon(
            imageVector = Icons.Rounded.Album,
            contentDescription = stringResource(R.string.cd_album_art),
            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.size(96.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun LikeHeartButton(
  isLiked: Boolean,
  onClick: () -> Unit,
) {
  IconButton(
    onClick = onClick,
    modifier = Modifier.minimumInteractiveComponentSize().testTag("like_button"),
  ) {
    Icon(
      imageVector = if (isLiked) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
      contentDescription = stringResource(R.string.cd_like),
      tint =
        if (isLiked) MaterialTheme.colorScheme.primary
        else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(28.dp),
    )
  }
}

@Composable
private fun EmptyStageView(
  hasNotificationAccess: Boolean,
  isSpotifyConnectConfigured: Boolean,
  isSpotifyConnectAuthenticated: Boolean,
  showClock: Boolean,
  clockText: String,
  layoutMode: LayoutOrientationMode,
  immersiveFullscreen: Boolean,
  onOpenNotificationAccess: () -> Unit,
  onOpenSpotifyApp: () -> Unit,
  onConnectSpotify: () -> Unit,
  onCycleLayoutMode: () -> Unit,
  onToggleFullscreen: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  Box(modifier = Modifier.fillMaxSize()) {
    // Generated dark stage backdrop illustration
    Image(
      painter = painterResource(id = R.drawable.img_stage_backdrop_1797396050666),
      contentDescription = stringResource(R.string.stage_backdrop_desc),
      contentScale = ContentScale.Crop,
      alpha = 0.42f,
      modifier = Modifier.fillMaxSize(),
    )

    Box(
      modifier =
        Modifier.fillMaxSize()
          .background(
            Brush.verticalGradient(
              colors =
                listOf(
                  MaterialTheme.colorScheme.background.copy(alpha = 0.55f),
                  MaterialTheme.colorScheme.background.copy(alpha = 0.88f),
                  MaterialTheme.colorScheme.background.copy(alpha = 0.98f),
                )
            )
          )
    )

    Column(
      modifier =
        Modifier.fillMaxSize()
          .windowInsetsPadding(WindowInsets.safeDrawing)
          .padding(horizontal = 24.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      StageTopBar(
        contextLabel = "FullStage • Modo PC",
        showClock = showClock,
        clockText = clockText,
        layoutMode = layoutMode,
        immersiveFullscreen = immersiveFullscreen,
        onCycleLayoutMode = onCycleLayoutMode,
        onToggleFullscreen = onToggleFullscreen,
        onOpenSettings = onOpenSettings,
      )

      Column(
        modifier =
          Modifier.fillMaxWidth()
            .weight(1f)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Surface(
          shape = RoundedCornerShape(24.dp),
          color = MaterialTheme.colorScheme.surface.copy(alpha = 0.86f),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.6f)),
          modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Surface(
              shape = CircleShape,
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
              modifier = Modifier.size(52.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector =
                    if (hasNotificationAccess) Icons.Rounded.GraphicEq
                    else Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(26.dp),
                )
              }
            }

            Text(
              text =
                if (hasNotificationAccess) stringResource(R.string.waiting_title)
                else stringResource(R.string.permission_needed_title),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
              text =
                if (hasNotificationAccess) stringResource(R.string.waiting_subtitle)
                else stringResource(R.string.permission_needed_subtitle),
              style = MaterialTheme.typography.bodyLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (!hasNotificationAccess) {
              Button(
                onClick = onOpenNotificationAccess,
                colors =
                  ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                  ),
                modifier = Modifier.fillMaxWidth().height(52.dp).testTag("grant_access_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.NotificationsActive,
                  contentDescription = null,
                  modifier = Modifier.padding(end = 8.dp),
                )
                Text(
                  text = stringResource(R.string.grant_access_cta),
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (hasNotificationAccess) {
                Button(
                  onClick = onOpenSpotifyApp,
                  colors =
                    ButtonDefaults.buttonColors(
                      containerColor = MaterialTheme.colorScheme.primary,
                      contentColor = MaterialTheme.colorScheme.onPrimary,
                    ),
                  modifier = Modifier.weight(1f).height(52.dp).testTag("open_spotify_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                  )
                  Text(
                    text = stringResource(R.string.open_spotify_cta),
                    fontWeight = FontWeight.Bold,
                  )
                }
              } else {
                OutlinedButton(
                  onClick = onOpenSpotifyApp,
                  modifier = Modifier.weight(1f).height(50.dp).testTag("open_spotify_button"),
                ) {
                  Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                  )
                  Text(stringResource(R.string.open_spotify_cta))
                }
              }
            }

            if (isSpotifyConnectConfigured && !isSpotifyConnectAuthenticated) {
              OutlinedButton(
                onClick = onConnectSpotify,
                modifier =
                  Modifier.fillMaxWidth().height(50.dp).testTag("connect_spotify_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Computer,
                  contentDescription = null,
                  modifier = Modifier.padding(end = 8.dp),
                )
                Text(stringResource(R.string.connect_spotify_cta))
              }
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(8.dp))
    }
  }
}

private fun formatCurrentTime(): String {
  return SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
}
