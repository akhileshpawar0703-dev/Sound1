package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SettingsApplications
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.SystemStatusHelper

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AutoListenSetupCard(
  notificationAccessGranted: Boolean,
  postNotificationsGranted: Boolean,
  autoBackgroundEnabled: Boolean,
  onPermissionsChanged: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val notifPermissionLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.RequestPermission(),
    ) {
      onPermissionsChanged()
    }

  val needsNotifAccess = !notificationAccessGranted
  val needsPostNotif =
    notificationAccessGranted &&
      autoBackgroundEnabled &&
      !postNotificationsGranted &&
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU

  if (!needsNotifAccess && !needsPostNotif) return

  ElevatedCard(
    modifier = modifier.fillMaxWidth(),
    shape = RoundedCornerShape(20.dp),
    colors =
      CardDefaults.elevatedCardColors(
        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.72f),
      ),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.NotificationsActive,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.onTertiaryContainer,
        )
        Text(
          text =
            if (needsNotifAccess) {
              stringResource(R.string.auto_setup_title)
            } else {
              stringResource(R.string.action_allow_bg_notif)
            },
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onTertiaryContainer,
        )
      }

      Text(
        text =
          if (needsNotifAccess) {
            stringResource(R.string.auto_setup_subtitle)
          } else {
            stringResource(R.string.settings_auto_bg_subtitle)
          },
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.9f),
      )

      if (needsNotifAccess) {
        Text(
          text = stringResource(R.string.auto_setup_restricted_hint),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.85f),
        )

        FlowRow(
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Button(
            onClick = { SystemStatusHelper.openNotificationListenerSettings(context) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("enable_notif_access_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Security,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(stringResource(R.string.action_enable_notif_access))
          }

          OutlinedButton(
            onClick = { SystemStatusHelper.openAppDetailsSettings(context) },
            modifier = Modifier.minimumInteractiveComponentSize().testTag("open_app_info_restricted_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.SettingsApplications,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.size(6.dp))
            Text(stringResource(R.string.action_open_app_info))
          }
        }
      } else if (needsPostNotif && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Button(
          onClick = { notifPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
          modifier = Modifier.minimumInteractiveComponentSize().testTag("allow_bg_notif_button"),
        ) {
          Text(stringResource(R.string.action_allow_bg_notif))
        }
      }
    }
  }
}
