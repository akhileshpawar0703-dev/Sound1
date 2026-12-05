package com.example

import android.app.Application
import com.example.audio.SoundboxAnnouncer
import com.example.data.PayChimeDatabase
import com.example.data.PaymentRepository
import com.example.data.SettingsRepository

class PayChimeApplication : Application() {
  val database: PayChimeDatabase by lazy { PayChimeDatabase.getInstance(this) }
  val paymentRepository: PaymentRepository by lazy { PaymentRepository(database.paymentDao()) }
  val settingsRepository: SettingsRepository by lazy { SettingsRepository(this) }
  val soundboxAnnouncer: SoundboxAnnouncer by lazy { SoundboxAnnouncer(this) }

  override fun onTerminate() {
    soundboxAnnouncer.shutdown()
    super.onTerminate()
  }
}
