package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.SoundboxLanguage
import com.example.model.SpeechSpeed
import com.example.model.VolumeLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.payChimeDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "paychime_settings",
)

data class SoundboxSettings(
  val storeName: String = "My Store",
  val merchantUpiId: String = "mystore@okaxis",
  val isSetupComplete: Boolean = false,
  val autoListenEnabled: Boolean = true,
  val autoBankSmsEnabled: Boolean = true,
  val autoBackgroundEnabled: Boolean = true,
  val language: SoundboxLanguage = SoundboxLanguage.EN,
  val volumeLevel: VolumeLevel = VolumeLevel.HIGH,
  val speechSpeed: SpeechSpeed = SpeechSpeed.NORMAL,
  val isMuted: Boolean = false,
  val chimeEnabled: Boolean = true,
  val vibrateEnabled: Boolean = true,
  val keepScreenAwake: Boolean = true,
  val demoRushHour: Boolean = false,
)

class SettingsRepository(private val context: Context) {

  private object Keys {
    val STORE_NAME = stringPreferencesKey("store_name")
    val MERCHANT_UPI_ID = stringPreferencesKey("merchant_upi_id")
    val SETUP_COMPLETE = booleanPreferencesKey("setup_complete")
    val AUTO_LISTEN = booleanPreferencesKey("auto_listen")
    val AUTO_BANK_SMS = booleanPreferencesKey("auto_bank_sms")
    val AUTO_BACKGROUND = booleanPreferencesKey("auto_background")
    val LANGUAGE = stringPreferencesKey("language")
    val VOLUME = stringPreferencesKey("volume")
    val SPEECH_SPEED = stringPreferencesKey("speech_speed")
    val MUTED = booleanPreferencesKey("muted")
    val CHIME = booleanPreferencesKey("chime")
    val VIBRATE = booleanPreferencesKey("vibrate")
    val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
    val DEMO_RUSH_HOUR = booleanPreferencesKey("demo_rush_hour")
  }

  val settings: Flow<SoundboxSettings> =
    context.payChimeDataStore.data.map { prefs ->
      SoundboxSettings(
        storeName = prefs[Keys.STORE_NAME]?.takeIf { it.isNotBlank() } ?: "My Store",
        merchantUpiId = prefs[Keys.MERCHANT_UPI_ID]?.takeIf { it.isNotBlank() } ?: "mystore@okaxis",
        isSetupComplete = prefs[Keys.SETUP_COMPLETE] ?: false,
        autoListenEnabled = prefs[Keys.AUTO_LISTEN] ?: true,
        autoBankSmsEnabled = prefs[Keys.AUTO_BANK_SMS] ?: true,
        autoBackgroundEnabled = prefs[Keys.AUTO_BACKGROUND] ?: true,
        language = SoundboxLanguage.fromCode(prefs[Keys.LANGUAGE]),
        volumeLevel = VolumeLevel.fromCode(prefs[Keys.VOLUME]),
        speechSpeed = SpeechSpeed.fromCode(prefs[Keys.SPEECH_SPEED]),
        isMuted = prefs[Keys.MUTED] ?: false,
        chimeEnabled = prefs[Keys.CHIME] ?: true,
        vibrateEnabled = prefs[Keys.VIBRATE] ?: true,
        keepScreenAwake = prefs[Keys.KEEP_AWAKE] ?: true,
        demoRushHour = prefs[Keys.DEMO_RUSH_HOUR] ?: false,
      )
    }

  suspend fun updateStoreName(name: String) {
    context.payChimeDataStore.edit {
      it[Keys.STORE_NAME] = name.trim().take(28).ifBlank { "My Store" }
    }
  }

  suspend fun updateMerchantUpiId(upiId: String) {
    val cleaned = upiId.trim().take(64).ifBlank { "mystore@okaxis" }
    context.payChimeDataStore.edit {
      it[Keys.MERCHANT_UPI_ID] = cleaned
      if (cleaned != "mystore@okaxis") {
        it[Keys.SETUP_COMPLETE] = true
      }
    }
  }

  suspend fun setSetupComplete(completed: Boolean) {
    context.payChimeDataStore.edit { it[Keys.SETUP_COMPLETE] = completed }
  }

  suspend fun setAutoListenEnabled(enabled: Boolean) {
    context.payChimeDataStore.edit { it[Keys.AUTO_LISTEN] = enabled }
  }

  suspend fun setAutoBankSmsEnabled(enabled: Boolean) {
    context.payChimeDataStore.edit { it[Keys.AUTO_BANK_SMS] = enabled }
  }

  suspend fun setAutoBackgroundEnabled(enabled: Boolean) {
    context.payChimeDataStore.edit { it[Keys.AUTO_BACKGROUND] = enabled }
  }

  suspend fun setLanguage(language: SoundboxLanguage) {
    context.payChimeDataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setVolumeLevel(level: VolumeLevel) {
    context.payChimeDataStore.edit { it[Keys.VOLUME] = level.code }
  }

  suspend fun setSpeechSpeed(speed: SpeechSpeed) {
    context.payChimeDataStore.edit { it[Keys.SPEECH_SPEED] = speed.code }
  }

  suspend fun setMuted(muted: Boolean) {
    context.payChimeDataStore.edit { it[Keys.MUTED] = muted }
  }

  suspend fun setChimeEnabled(enabled: Boolean) {
    context.payChimeDataStore.edit { it[Keys.CHIME] = enabled }
  }

  suspend fun setVibrateEnabled(enabled: Boolean) {
    context.payChimeDataStore.edit { it[Keys.VIBRATE] = enabled }
  }

  suspend fun setKeepScreenAwake(enabled: Boolean) {
    context.payChimeDataStore.edit { it[Keys.KEEP_AWAKE] = enabled }
  }

  suspend fun setDemoRushHour(enabled: Boolean) {
    context.payChimeDataStore.edit { it[Keys.DEMO_RUSH_HOUR] = enabled }
  }
}
