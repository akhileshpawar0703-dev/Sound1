package com.example

import android.app.Application
import com.example.audio.SoundboxAnnouncer
import com.example.data.PayChimeDatabase
import com.example.data.PaymentEntity
import com.example.data.PaymentRepository
import com.example.data.SettingsRepository
import com.example.data.SoundboxSettings
import com.example.domain.ParsedUpiNotification
import com.example.service.SoundboxForegroundService
import com.example.service.SystemStatusHelper
import java.util.Locale
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PayChimeApplication : Application() {
  val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

  val database: PayChimeDatabase by lazy { PayChimeDatabase.getInstance(this) }
  val paymentRepository: PaymentRepository by lazy { PaymentRepository(database.paymentDao()) }
  val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
  val soundboxAnnouncer: SoundboxAnnouncer by lazy { SoundboxAnnouncer(this) }

  private val latestSettings = MutableStateFlow(SoundboxSettings())

  override fun onCreate() {
    super.onCreate()
    applicationScope.launch {
      settingsRepository.settings.collect { settings ->
        latestSettings.value = settings
        syncBackgroundServiceState(settings)
      }
    }
  }

  fun currentAllowBankSms(): Boolean = latestSettings.value.autoBankSmsEnabled

  fun syncBackgroundServiceState(settings: SoundboxSettings = latestSettings.value) {
    val listenerEnabled = SystemStatusHelper.isNotificationAccessGranted(this)
    if (listenerEnabled && settings.autoBackgroundEnabled) {
      SoundboxForegroundService.start(this)
    } else {
      SoundboxForegroundService.stop(this)
    }
  }

  fun onAutomaticUpiPaymentDetected(parsed: ParsedUpiNotification) {
    applicationScope.launch {
      val settings = runCatching { settingsRepository.settings.first() }.getOrElse { latestSettings.value }
      if (!settings.autoListenEnabled) return@launch

      val firstWord =
        parsed.payerName
          .substringBefore(" ")
          .lowercase(Locale.ROOT)
          .filter { it.isLetterOrDigit() }
          .ifBlank { "upi" }
      val handle = "$firstWord${Random.nextInt(10, 99)}@${parsed.appId}"

      paymentRepository.recordPayment(
        PaymentEntity(
          amount = parsed.amount,
          payerName = parsed.payerName,
          upiHandle = handle,
          appId = parsed.appId,
          appName = parsed.appName,
          isSimulated = false,
          timestampMillis = System.currentTimeMillis(),
        ),
      )

      if (!settings.isMuted) {
        soundboxAnnouncer.announcePayment(
          amount = parsed.amount,
          language = settings.language,
          volume = settings.volumeLevel,
          speechRate = settings.speechSpeed.rate,
          chimeEnabled = settings.chimeEnabled,
          vibrateEnabled = settings.vibrateEnabled,
        )
      }
    }
  }

  override fun onTerminate() {
    soundboxAnnouncer.shutdown()
    super.onTerminate()
  }
}
