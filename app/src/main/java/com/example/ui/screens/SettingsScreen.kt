package com.example.ui.screens

import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.SoundboxLanguage
import com.example.model.SpeechSpeed
import com.example.model.VolumeLevel
import com.example.service.SystemStatusHelper
import com.example.ui.PayChimeUiState
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  uiState: PayChimeUiState,
  onUpdateStoreName: (String) -> Unit,
  onUpdateMerchantUpiId: (String) -> Unit,
  onSetupCompleteToggle: (Boolean) -> Unit,
  onLanguageSelected: (SoundboxLanguage) -> Unit,
  onVolumeSelected: (VolumeLevel) -> Unit,
  onSpeechSpeedSelected: (SpeechSpeed) -> Unit,
  onChimeToggle: (Boolean) -> Unit,
  onVibrateToggle: (Boolean) -> Unit,
  onKeepAwakeToggle: (Boolean) -> Unit,
  onTestVoice: () -> Unit,
  onOpenGuide: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var showEditStoreDialog by remember { mutableStateOf(false) }
  var showEditUpiDialog by remember { mutableStateOf(false) }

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

      // Merchant Profile Card
      item(key = "merchant_profile_card") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Text(
              text = stringResource(R.string.settings_store_section),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.store_name_dialog_title),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = uiState.settings.storeName,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              IconButton(
                onClick = { showEditStoreDialog = true },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_edit_store_button"),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.action_edit_store))
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = stringResource(R.string.qr_upi_id_label),
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                  text = uiState.settings.merchantUpiId,
                  fontFamily = JetBrainsMono,
                  style = MaterialTheme.typography.bodyLarge,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.onSurface,
                )
              }
              IconButton(
                onClick = { showEditUpiDialog = true },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("settings_edit_upi_button"),
              ) {
                Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.qr_edit_upi))
              }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.4f))

            SettingsSwitchRow(
              title = stringResource(R.string.setup_status_title),
              subtitle = stringResource(R.string.setup_status_subtitle),
              checked = uiState.settings.isSetupComplete,
              onCheckedChange = onSetupCompleteToggle,
              testTag = "setup_complete_switch",
            )
          }
        }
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

            Text(
              text = stringResource(R.string.settings_speech_speed),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              SpeechSpeed.entries.forEach { speed ->
                FilterChip(
                  selected = uiState.settings.speechSpeed == speed,
                  onClick = { onSpeechSpeedSelected(speed) },
                  label = { Text(speed.label) },
                  modifier = Modifier.testTag("speed_chip_${speed.code}"),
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

      // Guide Card
      item(key = "guide_link_card") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Row(
            modifier =
              Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(20.dp))
                .clickable(onClick = onOpenGuide)
                .padding(16.dp)
                .testTag("settings_open_guide_row"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = stringResource(R.string.settings_open_guide_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Text(
                text = stringResource(R.string.settings_open_guide_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }

  if (showEditStoreDialog) {
    var draftName by remember(uiState.settings.storeName) {
      mutableStateOf(uiState.settings.storeName)
    }
    AlertDialog(
      onDismissRequest = { showEditStoreDialog = false },
      title = { Text(stringResource(R.string.store_name_dialog_title)) },
      text = {
        OutlinedTextField(
          value = draftName,
          onValueChange = { if (it.length <= 28) draftName = it },
          singleLine = true,
          placeholder = { Text(stringResource(R.string.store_name_hint)) },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateStoreName(draftName)
            showEditStoreDialog = false
          },
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditStoreDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
  }

  if (showEditUpiDialog) {
    var draftUpi by remember(uiState.settings.merchantUpiId) {
      mutableStateOf(uiState.settings.merchantUpiId)
    }
    AlertDialog(
      onDismissRequest = { showEditUpiDialog = false },
      title = { Text(stringResource(R.string.qr_upi_id_label)) },
      text = {
        OutlinedTextField(
          value = draftUpi,
          onValueChange = { if (it.length <= 64) draftUpi = it },
          singleLine = true,
          placeholder = { Text(stringResource(R.string.qr_upi_id_hint)) },
          modifier = Modifier.fillMaxWidth(),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateMerchantUpiId(draftUpi)
            showEditUpiDialog = false
          },
        ) {
          Text(stringResource(R.string.save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showEditUpiDialog = false }) {
          Text(stringResource(R.string.cancel))
        }
      },
    )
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
