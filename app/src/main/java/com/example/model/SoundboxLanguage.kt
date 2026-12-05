package com.example.model

import java.util.Locale

enum class SoundboxLanguage(
  val code: String,
  val displayName: String,
  val localeTag: String,
  val rupeeUnit: String,
  val paiseUnit: String,
  val receivedSuffix: String,
) {
  EN("en", "English", "en-IN", "rupees", "paise", ""),
  HI("hi", "हिन्दी", "hi-IN", "रुपये", "पैसे", "प्राप्त हुए"),
  MR("mr", "मराठी", "mr-IN", "रुपये", "पैसे", "मिळाले"),
  TA("ta", "தமிழ்", "ta-IN", "ரூபாய்", "பைசா", "பெறப்பட்டது"),
  TE("te", "తెలుగు", "te-IN", "రూపాయలు", "పైసలు", "అందాయి"),
  BN("bn", "বাংলা", "bn-IN", "টাকা", "পয়সা", "পাওয়া গেছে");

  fun toLocale(): Locale = Locale.forLanguageTag(localeTag)

  companion object {
    fun fromCode(code: String?): SoundboxLanguage =
      entries.firstOrNull { it.code == code } ?: EN
  }
}

enum class VolumeLevel(val code: String, val label: String, val gain: Float) {
  LOW("low", "Low", 0.45f),
  MEDIUM("medium", "Medium", 0.75f),
  HIGH("high", "High", 1.0f);

  companion object {
    fun fromCode(code: String?): VolumeLevel =
      entries.firstOrNull { it.code == code } ?: HIGH
  }
}

enum class SpeechSpeed(val code: String, val label: String, val rate: Float) {
  SLOW("slow", "Relaxed", 0.80f),
  NORMAL("normal", "Standard", 0.92f),
  FAST("fast", "Brisk", 1.08f);

  companion object {
    fun fromCode(code: String?): SpeechSpeed =
      entries.firstOrNull { it.code == code } ?: NORMAL
  }
}
