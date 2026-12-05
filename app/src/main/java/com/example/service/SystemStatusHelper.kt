package com.example.service

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.os.PowerManager
import android.provider.Settings

data class SystemReadinessStatus(
  val notificationAccessGranted: Boolean,
  val batteryUnrestricted: Boolean,
  val mediaVolumePercent: Int,
)

object SystemStatusHelper {

  fun checkReadiness(context: Context): SystemReadinessStatus =
    SystemReadinessStatus(
      notificationAccessGranted = isNotificationListenerEnabled(context),
      batteryUnrestricted = isIgnoringBatteryOptimizations(context),
      mediaVolumePercent = getMediaVolumePercent(context),
    )

  fun isNotificationListenerEnabled(context: Context): Boolean {
    val enabledListeners =
      Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners")
        ?: return false
    val expected = ComponentName(context, UpiNotificationListenerService::class.java)
    return enabledListeners.split(":").any { raw ->
      ComponentName.unflattenFromString(raw) == expected ||
        raw.contains(UpiNotificationListenerService::class.java.name)
    }
  }

  fun isIgnoringBatteryOptimizations(context: Context): Boolean {
    val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return false
    return pm.isIgnoringBatteryOptimizations(context.packageName)
  }

  fun getMediaVolumePercent(context: Context): Int {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 100
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val current = am.getStreamVolume(AudioManager.STREAM_MUSIC)
    return ((current * 100f) / max).toInt().coerceIn(0, 100)
  }

  fun openNotificationAccessSettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(intent) }
  }

  fun openBatteryOptimizationSettings(context: Context) {
    val intent =
      Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    runCatching { context.startActivity(intent) }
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
