package com.example.service

import android.Manifest
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.model.SupportedUpiApps
import java.util.Locale
import java.util.concurrent.atomic.AtomicBoolean

data class InstalledUpiApp(
  val packageName: String,
  val label: String,
  val appId: String,
  val brandColorHex: Long,
)

data class UpiIntentResponse(
  val status: UpiTxnStatus,
  val txnId: String?,
  val approvalRefNo: String?,
  val txnRef: String?,
  val rawResponse: String,
)

enum class UpiTxnStatus {
  SUCCESS,
  SUBMITTED,
  FAILURE,
  CANCELLED,
}

data class SystemReadinessStatus(
  val mediaVolumePercent: Int,
  val installedUpiApps: List<InstalledUpiApp>,
  val notificationAccessGranted: Boolean = false,
  val listenerConnected: Boolean = false,
  val postNotificationsGranted: Boolean = true,
)

object SystemStatusHelper {

  private val listenerConnectedFlag = AtomicBoolean(false)

  fun setListenerConnected(connected: Boolean) {
    listenerConnectedFlag.set(connected)
  }

  fun checkReadiness(context: Context): SystemReadinessStatus {
    val notifGranted = isNotificationAccessGranted(context)
    if (notifGranted && !listenerConnectedFlag.get()) {
      requestListenerRebind(context)
    }
    return SystemReadinessStatus(
      mediaVolumePercent = getMediaVolumePercent(context),
      installedUpiApps = discoverInstalledUpiApps(context),
      notificationAccessGranted = notifGranted,
      listenerConnected = listenerConnectedFlag.get(),
      postNotificationsGranted = isPostNotificationsGranted(context),
    )
  }

  fun isNotificationAccessGranted(context: Context): Boolean {
    val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
    if (context.packageName in enabledPackages) return true
    val flat =
      runCatching {
        Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
      }.getOrNull().orEmpty()
    return flat.contains(context.packageName)
  }

  fun isPostNotificationsGranted(context: Context): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }

  fun requestListenerRebind(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      runCatching {
        NotificationListenerService.requestRebind(
          ComponentName(context, UpiNotificationListenerService::class.java),
        )
      }
    }
  }

  fun openNotificationListenerSettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val launched = runCatching { context.startActivity(intent) }.isSuccess
    if (!launched) {
      openAppDetailsSettings(context)
    }
  }

  fun openAppDetailsSettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(intent) }
  }

  fun openBatterySettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val launched = runCatching { context.startActivity(intent) }.isSuccess
    if (!launched) {
      openAppDetailsSettings(context)
    }
  }

  fun getMediaVolumePercent(context: Context): Int {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 100
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
    return ((current * 100f) / max).toInt().coerceIn(0, 100)
  }

  fun discoverInstalledUpiApps(context: Context): List<InstalledUpiApp> {
    val pm = context.packageManager
    val probeIntent = Intent(Intent.ACTION_VIEW, Uri.parse("upi://pay"))
    val resolved =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(probeIntent, PackageManager.ResolveInfoFlags.of(0))
      } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(probeIntent, 0)
      }

    return resolved
      .distinctBy { it.activityInfo.packageName }
      .map { info ->
        val pkg = info.activityInfo.packageName
        val known = SupportedUpiApps.findByPackage(pkg)
        val label = known?.displayName ?: info.loadLabel(pm).toString().trim().ifBlank { pkg }
        InstalledUpiApp(
          packageName = pkg,
          label = label,
          appId = known?.id ?: SupportedUpiApps.OTHER_UPI_ID,
          brandColorHex = known?.brandColorHex ?: 0xFF0B7A5C,
        )
      }
      .sortedBy { it.label }
  }

  fun buildUpiPaymentUri(
    upiId: String,
    merchantName: String,
    amount: Double? = null,
    note: String = "Payment to $merchantName",
    txnRef: String = "PC${System.currentTimeMillis()}",
  ): Uri {
    val builder =
      Uri.Builder()
        .scheme("upi")
        .authority("pay")
        .appendQueryParameter("pa", upiId.trim())
        .appendQueryParameter("pn", merchantName.trim())
        .appendQueryParameter("tn", note.trim())
        .appendQueryParameter("tr", txnRef)
        .appendQueryParameter("cu", "INR")
    if (amount != null && amount > 0.0) {
      builder.appendQueryParameter("am", String.format(Locale.US, "%.2f", amount))
    }
    return builder.build()
  }

  fun createUpiLaunchIntent(
    uri: Uri,
    targetPackage: String? = null,
  ): Intent =
    Intent(Intent.ACTION_VIEW, uri).apply {
      if (!targetPackage.isNullOrBlank()) {
        setPackage(targetPackage)
      }
    }

  fun parseUpiResponse(rawResponse: String?): UpiIntentResponse {
    if (rawResponse.isNullOrBlank()) {
      return UpiIntentResponse(
        status = UpiTxnStatus.CANCELLED,
        txnId = null,
        approvalRefNo = null,
        txnRef = null,
        rawResponse = "",
      )
    }

    val params =
      rawResponse
        .split("&")
        .mapNotNull { pair ->
          val idx = pair.indexOf('=')
          if (idx <= 0) null
          else pair.substring(0, idx).lowercase(Locale.ROOT) to pair.substring(idx + 1)
        }
        .toMap()

    val statusRaw = params["status"].orEmpty().uppercase(Locale.ROOT)
    val status =
      when {
        statusRaw == "SUCCESS" -> UpiTxnStatus.SUCCESS
        statusRaw == "SUBMITTED" || statusRaw == "PENDING" -> UpiTxnStatus.SUBMITTED
        statusRaw == "FAILURE" || statusRaw == "FAILED" -> UpiTxnStatus.FAILURE
        else -> UpiTxnStatus.CANCELLED
      }

    return UpiIntentResponse(
      status = status,
      txnId = params["txnid"],
      approvalRefNo = params["approvalrefno"],
      txnRef = params["txnref"],
      rawResponse = rawResponse,
    )
  }

  fun openTtsSettings(context: Context) {
    val intent =
      Intent("com.android.settings.TTS_SETTINGS").apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val launched = runCatching { context.startActivity(intent) }.isSuccess
    if (!launched) {
      val fallback =
        Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS).apply {
          addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
      runCatching { context.startActivity(fallback) }
    }
  }
}
