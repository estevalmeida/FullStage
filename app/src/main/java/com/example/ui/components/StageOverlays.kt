package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.LayoutOrientationMode
import com.example.model.QueueTrack
import com.example.model.StagePreferences
import com.example.util.formatDurationMs

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageSettingsSheet(
  preferences: StagePreferences,
  hasNotificationAccess: Boolean,
  isSpotifyConnectConfigured: Boolean,
  isSpotifyConnectAuthenticated: Boolean,
  onDismiss: () -> Unit,
  onKeepScreenOnChange: (Boolean) -> Unit,
  onAutoHideChange: (Boolean) -> Unit,
  onShowClockChange: (Boolean) -> Unit,
  onShowVisualizerChange: (Boolean) -> Unit,
  onDetectAnyPlayerChange: (Boolean) -> Unit,
  onLayoutModeChange: (LayoutOrientationMode) -> Unit,
  onOpenNotificationAccess: () -> Unit,
  onConnectSpotify: () -> Unit,
  onDisconnectSpotify: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier =
        Modifier.fillMaxWidth()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 24.dp)
          .navigationBarsPadding()
          .padding(bottom = 24.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      Text(
        text = stringResource(R.string.settings_title),
        style = MaterialTheme.typography.headlineMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )

      // Orientation Mode Picker
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.ScreenRotation,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = stringResource(R.string.pref_layout_mode),
            style = MaterialTheme.typography.titleMedium,
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LayoutChip(
            label = "Auto",
            selected = preferences.layoutMode == LayoutOrientationMode.AUTO,
            onClick = { onLayoutModeChange(LayoutOrientationMode.AUTO) },
            modifier = Modifier.weight(1f).testTag("layout_auto_chip"),
          )
          LayoutChip(
            label = "PC (Horizontal)",
            selected = preferences.layoutMode == LayoutOrientationMode.LANDSCAPE_PC,
            onClick = { onLayoutModeChange(LayoutOrientationMode.LANDSCAPE_PC) },
            modifier = Modifier.weight(1f).testTag("layout_landscape_chip"),
          )
          LayoutChip(
            label = "Vertical",
            selected = preferences.layoutMode == LayoutOrientationMode.PORTRAIT,
            onClick = { onLayoutModeChange(LayoutOrientationMode.PORTRAIT) },
            modifier = Modifier.weight(1f).testTag("layout_portrait_chip"),
          )
        }
      }

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      SettingsSwitchRow(
        title = stringResource(R.string.pref_keep_screen_on),
        subtitle = stringResource(R.string.pref_keep_screen_on_desc),
        checked = preferences.keepScreenOn,
        onCheckedChange = onKeepScreenOnChange,
        tag = "switch_keep_screen_on",
      )

      SettingsSwitchRow(
        title = stringResource(R.string.pref_auto_hide),
        subtitle = stringResource(R.string.pref_auto_hide_desc),
        checked = preferences.autoHideControls,
        onCheckedChange = onAutoHideChange,
        tag = "switch_auto_hide",
      )

      SettingsSwitchRow(
        title = stringResource(R.string.pref_show_clock),
        subtitle = stringResource(R.string.pref_show_clock_desc),
        checked = preferences.showClock,
        onCheckedChange = onShowClockChange,
        tag = "switch_show_clock",
      )

      SettingsSwitchRow(
        title = stringResource(R.string.pref_show_visualizer),
        subtitle = stringResource(R.string.pref_show_visualizer_desc),
        checked = preferences.showVisualizer,
        onCheckedChange = onShowVisualizerChange,
        tag = "switch_show_visualizer",
      )

      SettingsSwitchRow(
        title = stringResource(R.string.pref_any_player),
        subtitle = stringResource(R.string.pref_any_player_desc),
        checked = preferences.detectAnyPlayer,
        onCheckedChange = onDetectAnyPlayerChange,
        tag = "switch_any_player",
      )

      HorizontalDivider(color = MaterialTheme.colorScheme.outline)

      // Connection Status Cards
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector =
              if (hasNotificationAccess) Icons.Rounded.CheckCircle
              else Icons.Rounded.NotificationsActive,
            contentDescription = null,
            tint =
              if (hasNotificationAccess) MaterialTheme.colorScheme.primary
              else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text =
                if (hasNotificationAccess) "Leitor local do celular ativo"
                else "Leitor local precisa de permissão",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text =
                if (hasNotificationAccess) "Detecta o Spotify e players deste aparelho automaticamente."
                else "Ative o acesso às notificações para ler o Spotify local.",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          if (!hasNotificationAccess) {
            Button(
              onClick = onOpenNotificationAccess,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.primary,
                  contentColor = MaterialTheme.colorScheme.onPrimary,
                ),
              modifier = Modifier.testTag("settings_grant_access_button"),
            ) {
              Text("Ativar")
            }
          }
        }
      }

      if (isSpotifyConnectConfigured) {
        Surface(
          shape = RoundedCornerShape(16.dp),
          color = MaterialTheme.colorScheme.surfaceVariant,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.Computer,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
              )
              Text(
                text =
                  if (isSpotifyConnectAuthenticated) stringResource(R.string.spotify_connected_badge)
                  else "Espelhar PC via Spotify Connect",
                style = MaterialTheme.typography.titleMedium,
              )
            }
            if (isSpotifyConnectAuthenticated) {
              OutlinedButton(
                onClick = onDisconnectSpotify,
                modifier = Modifier.fillMaxWidth().testTag("disconnect_spotify_button"),
              ) {
                Text(stringResource(R.string.disconnect_spotify_cta))
              }
            } else {
              Button(
                onClick = onConnectSpotify,
                modifier = Modifier.fillMaxWidth().testTag("settings_connect_spotify_button"),
              ) {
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

@Composable
private fun LayoutChip(
  label: String,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  FilterChip(
    selected = selected,
    onClick = onClick,
    label = {
      Text(
        text = label,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        style = MaterialTheme.typography.labelMedium,
      )
    },
    colors =
      FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.primary,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
      ),
    modifier = modifier,
  )
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  tag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 16.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleMedium)
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      colors =
        SwitchDefaults.colors(
          checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
          checkedTrackColor = MaterialTheme.colorScheme.primary,
        ),
      modifier = Modifier.testTag(tag),
    )
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StageQueueSheet(
  queue: List<QueueTrack>,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
    contentColor = MaterialTheme.colorScheme.onSurface,
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).navigationBarsPadding(),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Text(
        text = stringResource(R.string.queue_title),
        style = MaterialTheme.typography.headlineMedium,
      )

      if (queue.isEmpty()) {
        Text(
          text = stringResource(R.string.queue_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(bottom = 28.dp),
        )
      } else {
        LazyColumn(
          modifier = Modifier.fillMaxWidth().padding(bottom = 20.dp),
          verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          items(queue, key = { "${it.id}_${it.title}" }) { item ->
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              if (!item.albumArtUrl.isNullOrBlank()) {
                AsyncImage(
                  model = item.albumArtUrl,
                  contentDescription = item.title,
                  contentScale = ContentScale.Crop,
                  modifier = Modifier.size(48.dp).clip(RoundedCornerShape(6.dp)),
                )
              } else {
                Surface(
                  shape = RoundedCornerShape(6.dp),
                  color = MaterialTheme.colorScheme.surfaceVariant,
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.MusicNote,
                    contentDescription = null,
                    modifier = Modifier.padding(12.dp),
                  )
                }
              }

              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = item.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = item.artist,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }

              Text(
                text = formatDurationMs(item.durationMs),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}
