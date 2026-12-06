package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableDoubleStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CurrencyFormatter
import com.example.domain.QrCodeGenerator
import com.example.domain.QrMatrix
import com.example.service.InstalledUpiApp
import com.example.service.SystemStatusHelper
import com.example.service.UpiIntentResponse
import com.example.ui.PayChimeUiState
import com.example.ui.theme.JetBrainsMono

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun QrPayScreen(
  uiState: PayChimeUiState,
  onCollectAmountChanged: (String) -> Unit,
  onQuickAmountClick: (Int) -> Unit,
  onUpdateMerchantUpiId: (String) -> Unit,
  onConfirmQrReceived: (String, String) -> Unit,
  onRealUpiIntentResult: (Double, String, String, UpiIntentResponse) -> Unit,
  onNotifyMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboardManager = LocalClipboardManager.current
  var showEditUpiDialog by remember { mutableStateOf(false) }
  var selectedReceivedAppId by remember { mutableStateOf("gpay") }

  var pendingAmount by remember { mutableDoubleStateOf(0.0) }
  var pendingAppName by remember { mutableStateOf("UPI App") }
  var pendingAppId by remember { mutableStateOf("other_upi") }

  val upiLauncher =
    rememberLauncherForActivityResult(
      contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
      val raw = result.data?.getStringExtra("response")
      val parsed = SystemStatusHelper.parseUpiResponse(raw)
      onRealUpiIntentResult(pendingAmount, pendingAppName, pendingAppId, parsed)
    }

  val parsedCollectAmount = uiState.collectAmountInput.toDoubleOrNull()?.takeIf { it >= 1.0 }
  val upiUri =
    remember(uiState.settings.merchantUpiId, uiState.settings.storeName, parsedCollectAmount) {
      SystemStatusHelper.buildUpiPaymentUri(
        upiId = uiState.settings.merchantUpiId,
        merchantName = uiState.settings.storeName,
        amount = parsedCollectAmount,
      )
    }
  val qrMatrix = remember(upiUri) { QrCodeGenerator.encode(upiUri.toString()) }

  val launchUpiPayment: (InstalledUpiApp?) -> Unit = { targetApp ->
    val amount = parsedCollectAmount
    if (amount == null || amount < 1.0 || amount > 100_000.0) {
      onNotifyMessage("Enter an amount between ₹1 and ₹1,00,000 before launching a UPI app.")
    } else {
      pendingAmount = amount
      pendingAppName = targetApp?.label ?: "UPI App"
      pendingAppId = targetApp?.appId ?: "other_upi"
      val intent = SystemStatusHelper.createUpiLaunchIntent(upiUri, targetApp?.packageName)
      runCatching { upiLauncher.launch(intent) }.onFailure {
        onNotifyMessage("No compatible UPI app found on this device. Use Confirm QR Received to announce.")
      }
    }
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 680.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item(key = "qr_header") {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            text = stringResource(R.string.qr_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Text(
            text = stringResource(R.string.qr_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Authentic Countertop UPI QR Standee Card
      item(key = "qr_standee") {
        ElevatedCard(
          shape = RoundedCornerShape(24.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
          elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
        ) {
          Column(modifier = Modifier.fillMaxWidth()) {
            Box(
              modifier =
                Modifier
                  .fillMaxWidth()
                  .background(MaterialTheme.colorScheme.primary)
                  .padding(vertical = 12.dp, horizontal = 16.dp),
              contentAlignment = Alignment.Center,
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.QrCode2,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.onPrimary,
                )
                Text(
                  text = stringResource(R.string.qr_scan_header),
                  style = MaterialTheme.typography.labelLarge,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary,
                )
              }
            }

            Column(
              modifier = Modifier.fillMaxWidth().padding(20.dp),
              horizontalAlignment = Alignment.CenterHorizontally,
              verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Text(
                text = uiState.settings.storeName,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
              )

              if (parsedCollectAmount != null) {
                Surface(
                  color = MaterialTheme.colorScheme.primaryContainer,
                  shape = RoundedCornerShape(99.dp),
                ) {
                  Text(
                    text = "Pay ${CurrencyFormatter.formatInr(parsedCollectAmount)}",
                    fontFamily = JetBrainsMono,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
                  )
                }
              }

              // Crisp Scannable QR Matrix
              Box(
                modifier =
                  Modifier
                    .size(216.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White)
                    .border(1.5.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(18.dp))
                    .padding(12.dp),
                contentAlignment = Alignment.Center,
              ) {
                if (qrMatrix != null) {
                  QrCodeCanvas(
                    matrix = qrMatrix,
                    modifier = Modifier.fillMaxSize().testTag("upi_qr_canvas"),
                  )
                }
              }

              // Merchant UPI ID + Copy + Edit
              Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                shape = RoundedCornerShape(14.dp),
              ) {
                Row(
                  modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Text(
                    text = uiState.settings.merchantUpiId,
                    fontFamily = JetBrainsMono,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                  IconButton(
                    onClick = {
                      clipboardManager.setText(AnnotatedString(uiState.settings.merchantUpiId))
                      onNotifyMessage("UPI ID copied.")
                    },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("copy_upi_id_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.ContentCopy,
                      contentDescription = stringResource(R.string.qr_copy_upi),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                  IconButton(
                    onClick = { showEditUpiDialog = true },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("edit_upi_id_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Edit,
                      contentDescription = stringResource(R.string.qr_edit_upi),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }
              }

              Text(
                text = "GPay  •  PhonePe  •  Paytm  •  BHIM  •  Amazon Pay  •  Any Bank UPI",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )

              OutlinedButton(
                onClick = {
                  val amountText = parsedCollectAmount?.let { CurrencyFormatter.formatInr(it) }
                  val shareUri =
                    QrCodeGenerator.createShareableStandeeUri(
                      context = context,
                      storeName = uiState.settings.storeName,
                      upiId = uiState.settings.merchantUpiId,
                      upiContent = upiUri.toString(),
                      amountFormatted = amountText,
                    )
                  if (shareUri != null) {
                    val shareIntent =
                      Intent(Intent.ACTION_SEND).apply {
                        type = "image/png"
                        putExtra(Intent.EXTRA_STREAM, shareUri)
                        putExtra(
                          Intent.EXTRA_TEXT,
                          "Pay ${uiState.settings.storeName} via UPI (${uiState.settings.merchantUpiId})" +
                            (amountText?.let { " — $it" } ?: ""),
                        )
                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                      }
                    runCatching {
                      context.startActivity(Intent.createChooser(shareIntent, "Share UPI QR Standee"))
                    }
                  } else {
                    onNotifyMessage("Unable to prepare QR standee image.")
                  }
                },
                modifier = Modifier.minimumInteractiveComponentSize().testTag("share_qr_standee_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Share,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(6.dp))
                Text(stringResource(R.string.qr_share_standee))
              }
            }
          }
        }
      }

      // Dynamic Amount + Collect / Confirm Card
      item(key = "qr_collect_controls") {
        ElevatedCard(
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surface),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Text(
              text = stringResource(R.string.qr_amount_optional),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )

            OutlinedTextField(
              value = uiState.collectAmountInput,
              onValueChange = onCollectAmountChanged,
              modifier = Modifier.fillMaxWidth().testTag("qr_amount_input"),
              singleLine = true,
              prefix = {
                Text(
                  text = "₹ ",
                  fontFamily = JetBrainsMono,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                )
              },
              trailingIcon = {
                if (uiState.collectAmountInput.isNotEmpty()) {
                  IconButton(
                    onClick = { onCollectAmountChanged("") },
                    modifier = Modifier.testTag("clear_qr_amount_button"),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Close,
                      contentDescription = stringResource(R.string.clear),
                    )
                  }
                }
              },
              placeholder = { Text(stringResource(R.string.amount_hint)) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              shape = RoundedCornerShape(14.dp),
            )

            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              listOf(50, 100, 200, 500, 1000).forEach { amt ->
                SuggestionChip(
                  onClick = { onQuickAmountClick(amt) },
                  label = { Text("₹$amt", fontFamily = JetBrainsMono) },
                  modifier = Modifier.testTag("qr_preset_$amt"),
                )
              }
            }

            Text(
              text = stringResource(R.string.qr_received_via),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            Row(
              modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              listOf(
                "gpay" to "GPay",
                "phonepe" to "PhonePe",
                "paytm" to "Paytm",
                "bhim" to "BHIM",
                "amazon_pay" to "Amazon Pay",
                "random" to "Other UPI",
              ).forEach { (id, label) ->
                FilterChip(
                  selected = selectedReceivedAppId == id,
                  onClick = { selectedReceivedAppId = id },
                  label = { Text(label) },
                  modifier = Modifier.testTag("qr_received_app_$id"),
                )
              }
            }

            Button(
              onClick = { onConfirmQrReceived(uiState.collectAmountInput, selectedReceivedAppId) },
              shape = RoundedCornerShape(14.dp),
              modifier = Modifier.fillMaxWidth().height(50.dp).testTag("confirm_qr_received_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.size(8.dp))
              Text(stringResource(R.string.qr_mark_received))
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))

            Text(
              text = stringResource(R.string.qr_installed_apps_title),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )

            if (uiState.installedUpiApps.isEmpty()) {
              Text(
                text = stringResource(R.string.qr_no_upi_apps_found),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              OutlinedButton(
                onClick = { launchUpiPayment(null) },
                modifier = Modifier.fillMaxWidth().minimumInteractiveComponentSize().testTag("launch_any_upi_button"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.OpenInNew,
                  contentDescription = null,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.size(8.dp))
                Text(stringResource(R.string.qr_open_upi_app))
              }
            } else {
              FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                uiState.installedUpiApps.forEach { app ->
                  FilledTonalButton(
                    onClick = { launchUpiPayment(app) },
                    modifier = Modifier.minimumInteractiveComponentSize().testTag("launch_upi_${app.appId}"),
                  ) {
                    Box(
                      modifier =
                        Modifier
                          .size(10.dp)
                          .clip(CircleShape)
                          .background(Color(app.brandColorHex)),
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(app.label)
                  }
                }
              }
            }
          }
        }
      }
    }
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
          modifier = Modifier.fillMaxWidth().testTag("merchant_upi_dialog_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            onUpdateMerchantUpiId(draftUpi)
            showEditUpiDialog = false
          },
          modifier = Modifier.testTag("merchant_upi_save_button"),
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
private fun QrCodeCanvas(
  matrix: QrMatrix,
  modifier: Modifier = Modifier,
) {
  Canvas(modifier = modifier) {
    val dim = matrix.size
    if (dim <= 0) return@Canvas
    val cellSize = size.minDimension / dim.toFloat()
    val offsetX = (size.width - cellSize * dim) / 2f
    val offsetY = (size.height - cellSize * dim) / 2f

    for (y in 0 until dim) {
      for (x in 0 until dim) {
        if (matrix[x, y]) {
          drawRect(
            color = Color(0xFF10181B),
            topLeft = Offset(offsetX + x * cellSize, offsetY + y * cellSize),
            size = Size(cellSize + 0.5f, cellSize + 0.5f),
          )
        }
      }
    }
  }
}
