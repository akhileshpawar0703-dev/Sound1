package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.service.SystemStatusHelper
import com.example.ui.PayChimeUiState

@Composable
fun GuideScreen(
  uiState: PayChimeUiState,
  onTestVoice: () -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  BackHandler(onBack = onBackClick)
  val context = LocalContext.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "guide_header") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.minimumInteractiveComponentSize().testTag("guide_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = "Back",
            )
          }
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
              text = stringResource(R.string.guide_title),
              style = MaterialTheme.typography.headlineMedium,
              color = MaterialTheme.colorScheme.onBackground,
            )
            Text(
              text = stringResource(R.string.guide_subtitle),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Hero Illustration Card
      item(key = "hero_illustration") {
        ElevatedCard(
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Image(
            painter = painterResource(id = R.drawable.img_soundbox_guide_1796488574299),
            contentDescription = "PayChime universal UPI soundbox setup illustration",
            contentScale = ContentScale.Crop,
            modifier =
              Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f),
          )
        }
      }

      // Live Readiness Check
      item(key = "readiness_card") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.guide_readiness_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            val notifGranted = uiState.readiness.notificationAccessGranted
            ReadinessRow(
              icon = Icons.Rounded.Payment,
              title = stringResource(R.string.guide_step_1_title),
              description = stringResource(R.string.guide_step_1_desc),
              isDone = notifGranted,
              statusLabel = if (notifGranted) "Active" else "Needed",
              actionLabel = stringResource(R.string.action_enable_notif_access),
              onActionClick = { SystemStatusHelper.openNotificationListenerSettings(context) },
              secondaryActionLabel = if (!notifGranted) "App Info" else null,
              onSecondaryActionClick = { SystemStatusHelper.openAppDetailsSettings(context) },
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            val vol = uiState.readiness.mediaVolumePercent
            val audioReady = uiState.ttsReady && vol >= 25
            ReadinessRow(
              icon = Icons.Rounded.RecordVoiceOver,
              title = stringResource(R.string.guide_step_2_title),
              description = "${stringResource(R.string.guide_step_2_desc)} Current media volume: $vol%.",
              isDone = audioReady,
              statusLabel = "Vol $vol%",
              actionLabel = stringResource(R.string.action_test_voice),
              onActionClick = onTestVoice,
              secondaryActionLabel = "Voice Settings",
              onSecondaryActionClick = { SystemStatusHelper.openTtsSettings(context) },
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            val bgReady = uiState.readiness.postNotificationsGranted && uiState.settings.autoBackgroundEnabled
            ReadinessRow(
              icon = Icons.Rounded.BluetoothAudio,
              title = stringResource(R.string.guide_step_3_title),
              description = stringResource(R.string.guide_step_3_desc),
              isDone = bgReady,
              statusLabel = if (bgReady) "Ready" else "Check",
              actionLabel = stringResource(R.string.action_battery_settings),
              onActionClick = { SystemStatusHelper.openBatterySettings(context) },
            )
          }
        }
      }

      // How Automatic Mode Works
      item(key = "how_it_works") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.guide_how_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            GuideInfoItem(
              number = "1",
              title = "Enable Notification Access (Once)",
              body =
                "Tap Enable Notification Access and turn on PayChime. On Android 13+ sideloaded APKs, if the toggle is greyed out, tap App Info → ⋮ (top right) → Allow restricted settings first.",
            )
            GuideInfoItem(
              number = "2",
              title = "Receive Money on Any UPI App",
              body =
                "Whenever a customer pays via Google Pay, PhonePe, Paytm, BHIM, BharatPe, or your bank SMS arrives, PayChime reads the credit alert automatically and speaks the amount aloud.",
            )
            GuideInfoItem(
              number = "3",
              title = "Zero Duplicate & Debit Protection",
              body =
                "PayChime automatically filters out outgoing payments, collect requests, OTPs, and promo offers—and prevents double announcements when both a UPI app and Bank SMS notify together.",
            )
          }
        }
      }

      // Shopkeeper Tips & Privacy
      item(key = "tips_privacy") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.guide_faq_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            TipRow(
              icon = Icons.Rounded.QrCode2,
              title = "Ensure your UPI app sends notifications",
              body =
                "Make sure notifications are enabled for GPay, PhonePe, Paytm, or Messages on this phone so PayChime receives the payment alert instantly.",
            )
            TipRow(
              icon = Icons.Rounded.BluetoothAudio,
              title = "Pair a Bluetooth speaker for loud shops",
              body =
                "Connect any mini Bluetooth speaker to your phone and set Volume to High in Settings for clear counter announcements.",
            )
            TipRow(
              icon = Icons.Rounded.Lock,
              title = "100% private & offline-first",
              body =
                "Notifications are parsed only in memory on your device—PayChime never uploads messages, UPI IDs, or payment history anywhere.",
            )
          }
        }
      }

      item(key = "guide_disclaimer") {
        Text(
          text = stringResource(R.string.safety_disclaimer),
          style = MaterialTheme.typography.labelSmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun ReadinessRow(
  icon: ImageVector,
  title: String,
  description: String,
  isDone: Boolean,
  statusLabel: String,
  actionLabel: String?,
  onActionClick: () -> Unit,
  secondaryActionLabel: String? = null,
  onSecondaryActionClick: (() -> Unit)? = null,
) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
      )
      Surface(
        color =
          if (isDone) {
            MaterialTheme.colorScheme.primaryContainer
          } else {
            MaterialTheme.colorScheme.tertiaryContainer
          },
        shape = RoundedCornerShape(99.dp),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (isDone) Icons.Rounded.CheckCircle else Icons.Rounded.Pending,
            contentDescription = null,
            tint =
              if (isDone) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onTertiaryContainer
              },
            modifier = Modifier.size(13.dp),
          )
          Text(
            text = statusLabel,
            style = MaterialTheme.typography.labelSmall,
            color =
              if (isDone) {
                MaterialTheme.colorScheme.onPrimaryContainer
              } else {
                MaterialTheme.colorScheme.onTertiaryContainer
              },
          )
        }
      }
    }

    Text(
      text = description,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    if (actionLabel != null) {
      Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = onActionClick,
          modifier = Modifier.minimumInteractiveComponentSize().testTag("guide_test_voice_button"),
        ) {
          Text(actionLabel)
        }
        if (secondaryActionLabel != null && onSecondaryActionClick != null) {
          OutlinedButton(
            onClick = onSecondaryActionClick,
            modifier = Modifier.minimumInteractiveComponentSize(),
          ) {
            Text(secondaryActionLabel)
          }
        }
      }
    }
  }
}

@Composable
private fun GuideInfoItem(
  number: String,
  title: String,
  body: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Box(
      modifier =
        Modifier
          .size(28.dp)
          .clip(CircleShape)
          .background(MaterialTheme.colorScheme.primaryContainer),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = number,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onPrimaryContainer,
      )
    }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun TipRow(
  icon: ImageVector,
  title: String,
  body: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(12.dp),
    verticalAlignment = Alignment.Top,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = MaterialTheme.colorScheme.primary,
      modifier = Modifier.padding(top = 2.dp),
    )
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.bodyLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.size(2.dp))
    }
  }
}
