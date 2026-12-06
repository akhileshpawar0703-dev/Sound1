package com.example.service

import android.app.Notification
import android.content.ComponentName
import android.os.Build
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.PayChimeApplication
import kotlin.math.roundToLong

class UpiNotificationListenerService : NotificationListenerService() {

  private data class SeenEntry(
    val key: String,
    val amountCents: Long,
    val sourcePkg: String,
    val timestampMillis: Long,
  )

  private val recentEntries = ArrayDeque<SeenEntry>()
  private val dedupLock = Any()

  override fun onListenerConnected() {
    super.onListenerConnected()
    SystemStatusHelper.setListenerConnected(true)
    (applicationContext as? PayChimeApplication)?.syncBackgroundServiceState()
  }

  override fun onListenerDisconnected() {
    super.onListenerDisconnected()
    SystemStatusHelper.setListenerConnected(false)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
      runCatching {
        requestRebind(ComponentName(this, UpiNotificationListenerService::class.java))
      }
    }
  }

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val notification = sbn?.notification ?: return
    val pkg = sbn.packageName ?: return
    if (pkg == packageName) return

    val flags = notification.flags
    if ((flags and Notification.FLAG_GROUP_SUMMARY) != 0) return
    if ((flags and Notification.FLAG_ONGOING_EVENT) != 0) return

    val extras = notification.extras ?: return
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
    val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
    val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

    val body =
      listOfNotNull(bigText, text, subText)
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .distinct()
        .joinToString(" ")

    val app = applicationContext as? PayChimeApplication ?: return
    val allowBankSms = app.currentAllowBankSms()

    val parsed =
      com.example.domain.UpiNotificationParser.parse(
        packageName = pkg,
        title = title,
        body = body,
        allowBankSms = allowBankSms,
      ) ?: return

    val fingerprint = "${sbn.key}|${parsed.rawSummary}"
    val amountCents = (parsed.amount * 100.0).roundToLong()
    val now = System.currentTimeMillis()

    if (isDuplicate(fingerprint, amountCents, pkg, now)) {
      return
    }

    app.onAutomaticUpiPaymentDetected(parsed)
  }

  private fun isDuplicate(
    fingerprint: String,
    amountCents: Long,
    sourcePkg: String,
    now: Long,
  ): Boolean =
    synchronized(dedupLock) {
      while (recentEntries.isNotEmpty() && now - recentEntries.first().timestampMillis > 20_000L) {
        recentEntries.removeFirst()
      }
      val exactDup = recentEntries.any { it.key == fingerprint && now - it.timestampMillis < 15_000L }
      // Prevent double announcement when both UPI app notification and bank SMS fire for the same payment
      val crossSourceDup =
        recentEntries.any {
          it.amountCents == amountCents &&
            it.sourcePkg != sourcePkg &&
            now - it.timestampMillis < 5_000L
        }
      if (exactDup || crossSourceDup) {
        true
      } else {
        recentEntries.addLast(SeenEntry(fingerprint, amountCents, sourcePkg, now))
        false
      }
    }
}
