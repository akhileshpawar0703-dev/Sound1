package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.PaymentEntity
import com.example.domain.CurrencyFormatter
import com.example.model.SupportedUpiApps
import com.example.ui.theme.JetBrainsMono

@Composable
fun PaymentReceiptDialog(
  payment: PaymentEntity,
  onDismiss: () -> Unit,
  onReplay: () -> Unit,
  onDelete: () -> Unit,
) {
  val appInfo = SupportedUpiApps.findById(payment.appId)
  val badgeColor = appInfo?.let { Color(it.brandColorHex) } ?: MaterialTheme.colorScheme.primary

  AlertDialog(
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier =
            Modifier
              .size(36.dp)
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
        Text(
          text = stringResource(R.string.receipt_title),
          style = MaterialTheme.typography.titleLarge,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "+${CurrencyFormatter.formatInr(payment.amount)}",
          fontFamily = JetBrainsMono,
          fontWeight = FontWeight.Bold,
          style = MaterialTheme.typography.headlineMedium,
          color = MaterialTheme.colorScheme.primary,
        )

        Surface(
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
          shape = RoundedCornerShape(14.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ReceiptDetailRow("Payer", payment.payerName)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ReceiptDetailRow("UPI Handle", payment.upiHandle)
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ReceiptDetailRow(
              "App / Mode",
              if (payment.isSimulated) "${payment.appName} (Demo)" else payment.appName,
            )
            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ReceiptDetailRow("Date & Time", CurrencyFormatter.formatFullDateTime(payment.timestampMillis))
          }
        }
      }
    },
    confirmButton = {
      Button(
        onClick = {
          onReplay()
          onDismiss()
        },
        modifier = Modifier.testTag("receipt_replay_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.VolumeUp,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.size(6.dp))
        Text("Replay")
      }
    },
    dismissButton = {
      Row {
        TextButton(
          onClick = {
            onDelete()
            onDismiss()
          },
          modifier = Modifier.testTag("receipt_delete_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.DeleteOutline,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.error,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.size(4.dp))
          Text(
            text = stringResource(R.string.receipt_delete),
            color = MaterialTheme.colorScheme.error,
          )
        }
        TextButton(onClick = onDismiss) {
          Text(stringResource(R.string.cancel))
        }
      }
    },
  )
}

@Composable
private fun ReceiptDetailRow(label: String, value: String) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = label,
      style = MaterialTheme.typography.bodyMedium,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    Text(
      text = value,
      style = MaterialTheme.typography.bodyMedium,
      fontWeight = FontWeight.SemiBold,
      color = MaterialTheme.colorScheme.onSurface,
    )
  }
}
