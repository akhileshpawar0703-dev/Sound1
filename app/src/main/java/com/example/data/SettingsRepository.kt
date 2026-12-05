package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.SoundboxLanguage
import com.example.model.SupportedUpiApps
import com.example.model.VolumeLevel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.payChimeDataStore: DataStore<Preferences> by preferencesDataStore(
  name = "paychime_settings",
)

data class SoundboxSettings(
  val storeName: String = "My Store",
  val language: SoundboxLanguage = SoundboxLanguage.EN,
  val volumeLevel: VolumeLevel = VolumeLevel.HIGH,
  val isMuted: Boolean = false,
  val chimeEnabled: Boolean = true,
  val vibrateEnabled: Boolean = true,
  val keepScreenAwake: Boolean = true,
  val counterModeEnabled: Boolean = false,
  val allowOtherUpiApps: Boolean = true,
  val disabledAppIds: Set<String> = emptySet(),
) {
  val enabledKnownAppIds: Set<String>
    get() = SupportedUpiApps.knownApps.map { it.id }.filterNot { it in disabledAppIds }.toSet()
}

class SettingsRepository(private val context: Context) {

  private object Keys {
    val STORE_NAME = stringPreferencesKey("store_name")
    val LANGUAGE = stringPreferencesKey("language")
    val VOLUME = stringPreferencesKey("volume")
    val MUTED = booleanPreferencesKey("muted")
    val CHIME = booleanPreferencesKey("chime")
    val VIBRATE = booleanPreferencesKey("vibrate")
    val KEEP_AWAKE = booleanPreferencesKey("keep_awake")
    val COUNTER_MODE = booleanPreferencesKey("counter_mode")
    val ALLOW_OTHER_UPI = booleanPreferencesKey("allow_other_upi")
    val DISABLED_APPS = stringSetPreferencesKey("disabled_apps")
  }

  val settings: Flow<SoundboxSettings> =
    context.payChimeDataStore.data.map { prefs ->
      SoundboxSettings(
        storeName = prefs[Keys.STORE_NAME]?.takeIf { it.isNotBlank() } ?: "My Store",
        language = SoundboxLanguage.fromCode(prefs[Keys.LANGUAGE]),
        volumeLevel = VolumeLevel.fromCode(prefs[Keys.VOLUME]),
        isMuted = prefs[Keys.MUTED] ?: false,
        chimeEnabled = prefs[Keys.CHIME] ?: true,
        vibrateEnabled = prefs[Keys.VIBRATE] ?: true,
        keepScreenAwake = prefs[Keys.KEEP_AWAKE] ?: true,
        counterModeEnabled = prefs[Keys.COUNTER_MODE] ?: false,
        allowOtherUpiApps = prefs[Keys.ALLOW_OTHER_UPI] ?: true,
        disabledAppIds = prefs[Keys.DISABLED_APPS] ?: emptySet(),
      )
    }

  suspend fun updateStoreName(name: String) {
    context.payChimeDataStore.edit { it[Keys.STORE_NAME] = name.trim().take(28).ifBlank { "My Store" } }
  }

  suspend fun setLanguage(language: SoundboxLanguage) {
    context.payChimeDataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setVolumeLevel(level: VolumeLevel) {
    context.payChimeDataStore.edit { it[Keys.VOLUME] = level.code }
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

  suspend fun setCounterModeEnabled(enabled: Boolean) {
    context.payChimeDataStore.edit { it[Keys.COUNTER_MODE] = enabled }
  }

  suspend fun setAllowOtherUpiApps(allow: Boolean) {
    context.payChimeDataStore.edit { it[Keys.ALLOW_OTHER_UPI] = allow }
  }

  suspend fun toggleKnownApp(appId: String, enabled: Boolean) {
    context.payChimeDataStore.edit { prefs ->
      val current = prefs[Keys.DISABLED_APPS]?.toMutableSet() ?: mutableSetOf()
      if (enabled) current.remove(appId) else current.add(appId)
      prefs[Keys.DISABLED_APPS] = current
    }
  }
}
