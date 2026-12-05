package com.example.ui.screens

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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.BluetoothAudio
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pending
import androidx.compose.material.icons.rounded.RecordVoiceOver
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "guide_header") {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

      // Live Readiness Checklist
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

            ReadinessStepRow(
              icon = Icons.Rounded.NotificationsActive,
              title = stringResource(R.string.guide_step_1_title),
              description = stringResource(R.string.guide_step_1_desc),
              isDone = uiState.readiness.notificationAccessGranted,
              statusLabel =
                if (uiState.readiness.notificationAccessGranted) "Enabled" else "Required",
              actionLabel =
                if (uiState.readiness.notificationAccessGranted) "Manage" else "Grant Access",
              onActionClick = { SystemStatusHelper.openNotificationAccessSettings(context) },
              testTag = "guide_notification_access_button",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            ReadinessStepRow(
              icon = Icons.Rounded.BatteryChargingFull,
              title = stringResource(R.string.guide_step_2_title),
              description = stringResource(R.string.guide_step_2_desc),
              isDone = uiState.readiness.batteryUnrestricted,
              statusLabel =
                if (uiState.readiness.batteryUnrestricted) "Unrestricted" else "Recommended",
              actionLabel =
                if (uiState.readiness.batteryUnrestricted) "Review" else "Battery Settings",
              onActionClick = { SystemStatusHelper.openBatteryOptimizationSettings(context) },
              testTag = "guide_battery_button",
            )

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            val vol = uiState.readiness.mediaVolumePercent
            val audioReady = uiState.ttsReady && vol >= 25
            ReadinessStepRow(
              icon = Icons.Rounded.RecordVoiceOver,
              title = stringResource(R.string.guide_step_3_title),
              description =
                "${stringResource(R.string.guide_step_3_desc)} Current media volume: $vol%.",
              isDone = audioReady,
              statusLabel = "Vol $vol%",
              actionLabel = stringResource(R.string.action_test_voice),
              onActionClick = onTestVoice,
              secondaryActionLabel = "Voice Settings",
              onSecondaryActionClick = { SystemStatusHelper.openTtsSettings(context) },
              testTag = "guide_test_voice_button",
            )
          }
        }
      }

      // How PayChime Works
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
              title = "Works with every UPI app",
              body =
                "Whenever a customer pays via Google Pay, PhonePe, Paytm, BHIM, Amazon Pay, CRED, WhatsApp Pay, or your bank app, Android shows a payment alert.",
            )
            GuideInfoItem(
              number = "2",
              title = "Smart credit-only detection",
              body =
                "PayChime automatically filters out outgoing payments, OTPs, failed requests, and promos—announcing only confirmed incoming payments.",
            )
            GuideInfoItem(
              number = "3",
              title = "Instant chime & regional voice",
              body =
                "Your device plays a clear bell chime and speaks the exact rupee & paise amount aloud in English, हिन्दी, मराठी, தமிழ், తెలుగు, or বাংলা.",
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
              icon = Icons.Rounded.BluetoothAudio,
              title = "Pair a Bluetooth speaker for loud shops",
              body =
                "Connect any mini Bluetooth speaker to your phone and set Volume to High in Settings for crystal-clear counter announcements.",
            )
            TipRow(
              icon = Icons.Rounded.Storefront,
              title = "Keep UPI app notifications ON",
              body =
                "Make sure notifications are enabled inside PhonePe Business, Google Pay for Business, Paytm, or BHIM so alerts arrive without delay.",
            )
            TipRow(
              icon = Icons.Rounded.Lock,
              title = "100% private & on-device",
              body =
                "PayChime never uploads your notifications, customer names, or payment history to any external server. Everything stays locally on your phone.",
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
private fun ReadinessStepRow(
  icon: ImageVector,
  title: String,
  description: String,
  isDone: Boolean,
  statusLabel: String,
  actionLabel: String,
  onActionClick: () -> Unit,
  testTag: String,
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

    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      if (isDone) {
        OutlinedButton(
          onClick = onActionClick,
          modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
        ) {
          Text(actionLabel)
        }
      } else {
        Button(
          onClick = onActionClick,
          modifier = Modifier.minimumInteractiveComponentSize().testTag(testTag),
        ) {
          Text(actionLabel)
        }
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
