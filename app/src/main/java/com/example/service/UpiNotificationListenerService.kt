package com.example.service

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import com.example.PayChimeApplication
import com.example.data.PaymentEntity
import com.example.domain.UpiNotificationParser
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToLong
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class UpiNotificationListenerService : NotificationListenerService() {

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
  private val recentDedupeMap = ConcurrentHashMap<String, Long>()

  override fun onNotificationPosted(sbn: StatusBarNotification?) {
    val notification = sbn?.notification ?: return
    val pkg = sbn.packageName ?: return

    // Never process our own foreground notification
    if (pkg == packageName) return

    // Skip persistent/ongoing status notifications or group summaries
    if ((notification.flags and Notification.FLAG_ONGOING_EVENT) != 0) return
    if ((notification.flags and Notification.FLAG_GROUP_SUMMARY) != 0) return

    val extras = notification.extras ?: return
    val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString()
    val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString()
    val bigText = extras.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
    val subText = extras.getCharSequence(Notification.EXTRA_SUB_TEXT)?.toString()

    serviceScope.launch {
      val app = application as? PayChimeApplication ?: return@launch
      val settings = app.settingsRepository.settings.first()

      val parsed =
        UpiNotificationParser.parse(
          packageName = pkg,
          title = title,
          text = text,
          bigText = bigText,
          subText = subText,
          enabledKnownAppIds = settings.enabledKnownAppIds,
          allowOtherApps = settings.allowOtherUpiApps,
        ) ?: return@launch

      val now = System.currentTimeMillis()
      val cents = (parsed.amount * 100.0).roundToLong()
      val dedupeKey = "${pkg}_$cents"
      val previousTs = recentDedupeMap[dedupeKey]
      if (previousTs != null && (now - previousTs) < DEDUPE_WINDOW_MS) {
        return@launch
      }
      recentDedupeMap[dedupeKey] = now
      pruneOldDedupeEntries(now)

      app.paymentRepository.recordPayment(
        PaymentEntity(
          amount = parsed.amount,
          payerName = parsed.payerName,
          upiHandle = parsed.upiHandle,
          appId = parsed.appId,
          appName = parsed.appName,
          isSimulated = false,
          timestampMillis = now,
        ),
      )

      if (!settings.isMuted) {
        app.soundboxAnnouncer.announcePayment(
          amount = parsed.amount,
          language = settings.language,
          volume = settings.volumeLevel,
          chimeEnabled = settings.chimeEnabled,
          vibrateEnabled = settings.vibrateEnabled,
        )
      }
    }
  }

  private fun pruneOldDedupeEntries(now: Long) {
    if (recentDedupeMap.size <= 30) return
    val iterator = recentDedupeMap.entries.iterator()
    while (iterator.hasNext()) {
      val entry = iterator.next()
      if (now - entry.value > DEDUPE_WINDOW_MS * 2) {
        iterator.remove()
      }
    }
  }

  override fun onDestroy() {
    serviceScope.cancel()
    super.onDestroy()
  }

  companion object {
    private const val DEDUPE_WINDOW_MS = 8_000L
  }
}
