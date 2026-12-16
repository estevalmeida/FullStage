package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.NowPlayingTrack
import com.example.model.PlaybackSource
import com.example.model.RepeatMode
import com.example.util.formatDurationMs

@Composable
fun TransportControlsDock(
  track: NowPlayingTrack,
  livePositionMs: Long,
  volumeFraction: Float,
  isWideLayout: Boolean,
  onPlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onSeekTo: (Long) -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
  onVolumeChange: (Float) -> Unit,
  onToggleMute: () -> Unit,
  onOpenQueue: () -> Unit,
  onOpenSettings: () -> Unit,
  onUserInteraction: () -> Unit,
  modifier: Modifier = Modifier,
) {
  var isDraggingSeek by remember(track.id) { mutableStateOf(false) }
  var dragProgressFraction by remember(track.id) { mutableFloatStateOf(0f) }

  val safeDuration = track.durationMs.coerceAtLeast(1L)
  val actualFraction = (livePositionMs.toFloat() / safeDuration.toFloat()).coerceIn(0f, 1f)
  val displayedFraction = if (isDraggingSeek) dragProgressFraction else actualFraction
  val displayedTimeMs =
    if (isDraggingSeek) (dragProgressFraction * safeDuration).toLong() else livePositionMs

  val isSpotifyConnect = track.source == PlaybackSource.SPOTIFY_CONNECT

  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(if (isWideLayout) 8.dp else 12.dp),
  ) {
    // Sleek PC-style Progress Seekbar with tabular timestamps
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = formatDurationMs(displayedTimeMs),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Slider(
        value = displayedFraction,
        onValueChange = { fraction ->
          onUserInteraction()
          isDraggingSeek = true
          dragProgressFraction = fraction
        },
        onValueChangeFinished = {
          onUserInteraction()
          val targetMs = (dragProgressFraction * safeDuration).toLong()
          isDraggingSeek = false
          onSeekTo(targetMs)
        },
        enabled = track.canSeek && track.durationMs > 0L,
        modifier = Modifier.weight(1f).testTag("seek_slider"),
        colors =
          SliderDefaults.colors(
            thumbColor =
              if (isDraggingSeek) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onBackground,
            activeTrackColor =
              if (isDraggingSeek) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onBackground,
            inactiveTrackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f),
          ),
      )

      Text(
        text = formatDurationMs(track.durationMs),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    if (isWideLayout) {
      // Authentic PC Spotify Fullscreen 3-zone bottom row
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        // Left: Device indicator pill
        DeviceIndicatorPill(
          deviceName = track.deviceName,
          isConnect = isSpotifyConnect,
          modifier = Modifier.weight(1f, fill = false),
        )

        // Center: Transport buttons
        TransportCluster(
          track = track,
          showShuffleAndRepeat = isSpotifyConnect,
          onPlayPause = {
            onUserInteraction()
            onPlayPause()
          },
          onPrevious = {
            onUserInteraction()
            onPrevious()
          },
          onNext = {
            onUserInteraction()
            onNext()
          },
          onToggleShuffle = {
            onUserInteraction()
            onToggleShuffle()
          },
          onCycleRepeat = {
            onUserInteraction()
            onCycleRepeat()
          },
        )

        // Right: Volume + Queue + Settings
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          VolumeControlStrip(
            volumeFraction = volumeFraction,
            onVolumeChange = {
              onUserInteraction()
              onVolumeChange(it)
            },
            onToggleMute = {
              onUserInteraction()
              onToggleMute()
            },
          )

          if (isSpotifyConnect) {
            IconButton(
              onClick = {
                onUserInteraction()
                onOpenQueue()
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("queue_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(R.string.cd_queue),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }

          IconButton(
            onClick = {
              onUserInteraction()
              onOpenSettings()
            },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("dock_settings_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = stringResource(R.string.cd_settings),
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      // Portrait stacked transport + compact utility strip
      Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        TransportCluster(
          track = track,
          showShuffleAndRepeat = isSpotifyConnect,
          onPlayPause = {
            onUserInteraction()
            onPlayPause()
          },
          onPrevious = {
            onUserInteraction()
            onPrevious()
          },
          onNext = {
            onUserInteraction()
            onNext()
          },
          onToggleShuffle = {
            onUserInteraction()
            onToggleShuffle()
          },
          onCycleRepeat = {
            onUserInteraction()
            onCycleRepeat()
          },
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        DeviceIndicatorPill(
          deviceName = track.deviceName,
          isConnect = isSpotifyConnect,
          modifier = Modifier.weight(1f, fill = false),
        )

        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          VolumeControlStrip(
            volumeFraction = volumeFraction,
            onVolumeChange = {
              onUserInteraction()
              onVolumeChange(it)
            },
            onToggleMute = {
              onUserInteraction()
              onToggleMute()
            },
            sliderWidth = 88.dp,
          )

          if (isSpotifyConnect) {
            IconButton(
              onClick = {
                onUserInteraction()
                onOpenQueue()
              },
              modifier = Modifier.minimumInteractiveComponentSize().testTag("queue_button"),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.QueueMusic,
                contentDescription = stringResource(R.string.cd_queue),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun TransportCluster(
  track: NowPlayingTrack,
  showShuffleAndRepeat: Boolean,
  onPlayPause: () -> Unit,
  onPrevious: () -> Unit,
  onNext: () -> Unit,
  onToggleShuffle: () -> Unit,
  onCycleRepeat: () -> Unit,
) {
  val playInteractionSource = remember { MutableInteractionSource() }
  val isPlayPressed by playInteractionSource.collectIsPressedAsState()
  val playScale by
    animateFloatAsState(
      targetValue = if (isPlayPressed) 0.91f else 1f,
      animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
      label = "playButtonScale",
    )

  Row(
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    if (showShuffleAndRepeat) {
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
          onClick = onToggleShuffle,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("shuffle_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Shuffle,
            contentDescription = stringResource(R.string.cd_shuffle),
            tint =
              if (track.isShuffle) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        ActiveDot(visible = track.isShuffle)
      }
    }

    IconButton(
      onClick = onPrevious,
      enabled = track.canSkipPrevious,
      modifier = Modifier.size(52.dp).testTag("previous_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.SkipPrevious,
        contentDescription = stringResource(R.string.cd_previous),
        tint = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.size(34.dp),
      )
    }

    Surface(
      onClick = onPlayPause,
      interactionSource = playInteractionSource,
      shape = CircleShape,
      color = MaterialTheme.colorScheme.onBackground,
      contentColor = MaterialTheme.colorScheme.background,
      modifier = Modifier.size(62.dp).scale(playScale).testTag("play_pause_button"),
    ) {
      Box(contentAlignment = Alignment.Center) {
        Icon(
          imageVector =
            if (track.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
          contentDescription = stringResource(R.string.cd_play_pause),
          modifier = Modifier.size(34.dp),
        )
      }
    }

    IconButton(
      onClick = onNext,
      enabled = track.canSkipNext,
      modifier = Modifier.size(52.dp).testTag("next_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.SkipNext,
        contentDescription = stringResource(R.string.cd_next),
        tint = MaterialTheme.colorScheme.onBackground,
        modifier = Modifier.size(34.dp),
      )
    }

    if (showShuffleAndRepeat) {
      val repeatActive = track.repeatMode != RepeatMode.OFF
      Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
          onClick = onCycleRepeat,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("repeat_button"),
        ) {
          Icon(
            imageVector =
              if (track.repeatMode == RepeatMode.TRACK) Icons.Rounded.RepeatOne
              else Icons.Rounded.Repeat,
            contentDescription = stringResource(R.string.cd_repeat),
            tint =
              if (repeatActive) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        ActiveDot(visible = repeatActive)
      }
    }
  }
}

@Composable
private fun ActiveDot(visible: Boolean) {
  Box(
    modifier =
      Modifier.size(4.dp)
        .clip(CircleShape)
        .background(if (visible) MaterialTheme.colorScheme.primary else Color.Transparent)
  )
}

@Composable
private fun DeviceIndicatorPill(
  deviceName: String,
  isConnect: Boolean,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(50),
    color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.1f),
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = if (isConnect) Icons.Rounded.Computer else Icons.Rounded.Smartphone,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(16.dp),
      )
      Text(
        text = deviceName,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onBackground,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun VolumeControlStrip(
  volumeFraction: Float,
  onVolumeChange: (Float) -> Unit,
  onToggleMute: () -> Unit,
  sliderWidth: androidx.compose.ui.unit.Dp = 108.dp,
) {
  Row(verticalAlignment = Alignment.CenterVertically) {
    IconButton(
      onClick = onToggleMute,
      modifier = Modifier.minimumInteractiveComponentSize().testTag("mute_button"),
    ) {
      Icon(
        imageVector =
          when {
            volumeFraction <= 0.01f -> Icons.AutoMirrored.Rounded.VolumeOff
            volumeFraction < 0.5f -> Icons.AutoMirrored.Rounded.VolumeDown
            else -> Icons.AutoMirrored.Rounded.VolumeUp
          },
        contentDescription = stringResource(R.string.cd_volume),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Spacer(modifier = Modifier.width(2.dp))
    Slider(
      value = volumeFraction,
      onValueChange = onVolumeChange,
      modifier = Modifier.widthIn(min = 72.dp, max = sliderWidth).height(32.dp).testTag("volume_slider"),
      colors =
        SliderDefaults.colors(
          thumbColor = MaterialTheme.colorScheme.onBackground,
          activeTrackColor = MaterialTheme.colorScheme.onBackground,
          inactiveTrackColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.22f),
        ),
    )
  }
}
