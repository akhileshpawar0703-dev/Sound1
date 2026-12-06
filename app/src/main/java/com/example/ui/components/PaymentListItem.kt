package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PaymentEntity
import com.example.domain.CurrencyFormatter
import com.example.model.SupportedUpiApps
import com.example.ui.theme.JetBrainsMono

@Composable
fun PaymentListItem(
  payment: PaymentEntity,
  onReplayClick: () -> Unit,
  modifier: Modifier = Modifier,
  onItemClick: (() -> Unit)? = null,
) {
  val appInfo = SupportedUpiApps.findById(payment.appId)
  val badgeColor =
    if (appInfo != null) {
      Color(appInfo.brandColorHex)
    } else {
      MaterialTheme.colorScheme.primary
    }

  val rowModifier =
    if (onItemClick != null) {
      modifier.fillMaxWidth().clickable(onClick = onItemClick).padding(vertical = 10.dp)
    } else {
      modifier.fillMaxWidth().padding(vertical = 10.dp)
    }

  Row(
    modifier = rowModifier,
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Box(
      modifier =
        Modifier
          .size(42.dp)
          .clip(CircleShape)
          .background(badgeColor.copy(alpha = 0.14f)),
      contentAlignment = Alignment.Center,
    ) {
      Text(
        text = appInfo?.shortCode ?: payment.payerName.take(1).uppercase(),
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.Bold,
        color = badgeColor,
      )
    }

    Column(
      modifier = Modifier.weight(1f),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = payment.payerName,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        if (payment.isSimulated) {
          Surface(
            color = MaterialTheme.colorScheme.tertiaryContainer,
            shape = RoundedCornerShape(99.dp),
          ) {
            Text(
              text = "Demo",
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onTertiaryContainer,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
            )
          }
        }
      }
      Text(
        text = "${payment.appName} • ${payment.upiHandle}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }

    Column(horizontalAlignment = Alignment.End) {
      Text(
        text = "+${CurrencyFormatter.formatInr(payment.amount)}",
        fontFamily = JetBrainsMono,
        fontWeight = FontWeight.Bold,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
      )
      Text(
        text = CurrencyFormatter.formatTime(payment.timestampMillis),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }

    IconButton(
      onClick = onReplayClick,
      modifier =
        Modifier
          .minimumInteractiveComponentSize()
          .testTag("replay_payment_${payment.id}"),
    ) {
      Icon(
        imageVector = Icons.Rounded.VolumeUp,
        contentDescription = stringResource(R.string.action_replay),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
