package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.model.SoundboxLanguage
import com.example.model.SupportedUpiApps
import com.example.model.VolumeLevel
import com.example.service.SystemStatusHelper
import com.example.ui.PayChimeUiState

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: PayChimeUiState,
  onLanguageSelected: (SoundboxLanguage) -> Unit,
  onVolumeSelected: (VolumeLevel) -> Unit,
  onChimeToggle: (Boolean) -> Unit,
  onVibrateToggle: (Boolean) -> Unit,
  onKeepAwakeToggle: (Boolean) -> Unit,
  onCounterModeToggle: (Boolean) -> Unit,
  onAllowOtherUpiToggle: (Boolean) -> Unit,
  onKnownAppToggle: (String, Boolean) -> Unit,
  onTestVoice: () -> Unit,
  onNotifyMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val notificationPermLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
      if (granted) {
        onCounterModeToggle(true)
      } else {
        onCounterModeToggle(true)
        onNotifyMessage("Background Counter Mode started. Allow notifications in app settings to see its status bar indicator.")
      }
    }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "settings_header") {
        Text(
          text = stringResource(R.string.nav_settings),
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.onBackground,
        )
      }

      // Voice & Audio Settings Card
      item(key = "voice_audio_card") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.settings_voice_section),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Text(
              text = stringResource(R.string.settings_language),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              SoundboxLanguage.entries.forEach { lang ->
                FilterChip(
                  selected = uiState.settings.language == lang,
                  onClick = { onLanguageSelected(lang) },
                  label = { Text(lang.displayName) },
                  modifier = Modifier.testTag("lang_chip_${lang.code}"),
                )
              }
            }

            Text(
              text = stringResource(R.string.settings_volume),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              VolumeLevel.entries.forEach { level ->
                FilterChip(
                  selected = uiState.settings.volumeLevel == level,
                  onClick = { onVolumeSelected(level) },
                  label = { Text(level.label) },
                  modifier = Modifier.testTag("volume_chip_${level.code}"),
                )
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            SettingsSwitchRow(
              title = stringResource(R.string.settings_chime_title),
              subtitle = stringResource(R.string.settings_chime_subtitle),
              checked = uiState.settings.chimeEnabled,
              onCheckedChange = onChimeToggle,
              testTag = "chime_switch",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            SettingsSwitchRow(
              title = stringResource(R.string.settings_vibrate_title),
              subtitle = stringResource(R.string.settings_vibrate_subtitle),
              checked = uiState.settings.vibrateEnabled,
              onCheckedChange = onVibrateToggle,
              testTag = "vibrate_switch",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            SettingsSwitchRow(
              title = stringResource(R.string.settings_keep_awake_title),
              subtitle = stringResource(R.string.settings_keep_awake_subtitle),
              checked = uiState.settings.keepScreenAwake,
              onCheckedChange = onKeepAwakeToggle,
              testTag = "keep_awake_switch",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            SettingsSwitchRow(
              title = stringResource(R.string.settings_counter_service_title),
              subtitle = stringResource(R.string.settings_counter_service_subtitle),
              checked = uiState.settings.counterModeEnabled,
              onCheckedChange = { wantEnabled ->
                if (wantEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                  val hasPerm =
                    ContextCompat.checkSelfPermission(
                      context,
                      Manifest.permission.POST_NOTIFICATIONS,
                    ) == PackageManager.PERMISSION_GRANTED
                  if (hasPerm) {
                    onCounterModeToggle(true)
                  } else {
                    notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                  }
                } else {
                  onCounterModeToggle(wantEnabled)
                }
              },
              testTag = "counter_mode_switch",
            )

            Row(
              modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Button(
                onClick = onTestVoice,
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("settings_test_voice_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.RecordVoiceOver,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = stringResource(R.string.action_test_voice),
                  modifier = Modifier.padding(start = 8.dp),
                )
              }

              OutlinedButton(
                onClick = { SystemStatusHelper.openTtsSettings(context) },
                modifier = Modifier.weight(1f).minimumInteractiveComponentSize().testTag("tts_settings_button"),
              ) {
                Text(stringResource(R.string.settings_tts_settings))
              }
            }
          }
        }
      }

      // Supported UPI Apps Card
      item(key = "upi_apps_card") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text(
                text = stringResource(R.string.settings_upi_apps_section),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.settings_upi_apps_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }

            SettingsSwitchRow(
              title = stringResource(R.string.settings_all_other_upi),
              subtitle = stringResource(R.string.settings_all_other_upi_subtitle),
              checked = uiState.settings.allowOtherUpiApps,
              onCheckedChange = onAllowOtherUpiToggle,
              testTag = "other_upi_switch",
            )

            SupportedUpiApps.knownApps.forEach { app ->
              HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
              val enabled = app.id !in uiState.settings.disabledAppIds
              val installed = app.id in uiState.installedAppIds
              val brandColor = Color(app.brandColorHex)

              Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                Box(
                  modifier =
                    Modifier
                      .size(38.dp)
                      .clip(CircleShape)
                      .background(brandColor.copy(alpha = 0.14f)),
                  contentAlignment = Alignment.Center,
                ) {
                  Text(
                    text = app.shortCode,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = brandColor,
                  )
                }

                Row(
                  modifier = Modifier.weight(1f),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Text(
                    text = app.displayName,
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  if (installed) {
                    Surface(
                      color = MaterialTheme.colorScheme.primaryContainer,
                      shape = RoundedCornerShape(99.dp),
                    ) {
                      Text(
                        text = stringResource(R.string.installed_badge),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                      )
                    }
                  }
                }

                Switch(
                  checked = enabled,
                  onCheckedChange = { onKnownAppToggle(app.id, it) },
                  modifier = Modifier.testTag("upi_app_switch_${app.id}"),
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun SettingsSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
    )
  }
}
