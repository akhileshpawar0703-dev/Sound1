package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import android.os.Bundle
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import com.example.domain.SpeechPhraseFormatter
import com.example.model.SoundboxLanguage
import com.example.model.VolumeLevel
import java.util.Locale
import java.util.UUID
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SoundboxAnnouncer(private val context: Context) {

  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

  private val _isSpeaking = MutableStateFlow(false)
  val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

  private val _ttsReady = MutableStateFlow(false)
  val ttsReady: StateFlow<Boolean> = _ttsReady.asStateFlow()

  private var tts: TextToSpeech? = null
  private var announceJob: Job? = null
  private var activeFocusRequest: AudioFocusRequest? = null

  init {
    initTts()
  }

  private fun initTts() {
    tts =
      TextToSpeech(context.applicationContext) { status ->
        if (status == TextToSpeech.SUCCESS) {
          val engine = tts ?: return@TextToSpeech
          engine.setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
              .build(),
          )
          engine.setSpeechRate(0.92f)
          engine.setOnUtteranceProgressListener(
            object : UtteranceProgressListener() {
              override fun onStart(utteranceId: String?) {
                _isSpeaking.value = true
              }

              override fun onDone(utteranceId: String?) {
                _isSpeaking.value = false
                abandonFocus()
              }

              @Deprecated("Deprecated in Java")
              override fun onError(utteranceId: String?) {
                _isSpeaking.value = false
                abandonFocus()
              }

              override fun onError(utteranceId: String?, errorCode: Int) {
                _isSpeaking.value = false
                abandonFocus()
              }

              override fun onStop(utteranceId: String?, interrupted: Boolean) {
                _isSpeaking.value = false
                abandonFocus()
              }
            },
          )
          _ttsReady.value = true
        } else {
          _ttsReady.value = false
        }
      }
  }

  fun announcePayment(
    amount: Double,
    language: SoundboxLanguage,
    volume: VolumeLevel,
    speechRate: Float = 0.92f,
    chimeEnabled: Boolean,
    vibrateEnabled: Boolean,
  ) {
    if (vibrateEnabled) {
      triggerHapticPulse()
    }

    announceJob?.cancel()
    announceJob =
      scope.launch {
        requestAudioFocus()
        _isSpeaking.value = true
        if (chimeEnabled) {
          playChimeBell(volume.gain)
          delay(90)
        }
        val phrase = SpeechPhraseFormatter.formatAnnouncement(amount, language)
        speakText(phrase, language, volume.gain, speechRate)
      }
  }

  fun stop() {
    announceJob?.cancel()
    try {
      tts?.stop()
    } catch (_: Throwable) {
    }
    _isSpeaking.value = false
    abandonFocus()
  }

  fun isLanguageAvailable(language: SoundboxLanguage): Boolean {
    val engine = tts ?: return false
    val result = engine.isLanguageAvailable(language.toLocale())
    return result >= TextToSpeech.LANG_AVAILABLE
  }

  private fun speakText(
    text: String,
    language: SoundboxLanguage,
    gain: Float,
    speechRate: Float,
  ) {
    val engine = tts
    if (engine == null || !_ttsReady.value) {
      _isSpeaking.value = false
      abandonFocus()
      return
    }

    val targetLocale = language.toLocale()
    val availability = engine.isLanguageAvailable(targetLocale)
    val chosenLocale =
      when {
        availability >= TextToSpeech.LANG_AVAILABLE -> targetLocale
        engine.isLanguageAvailable(Locale.forLanguageTag("en-IN")) >= TextToSpeech.LANG_AVAILABLE ->
          Locale.forLanguageTag("en-IN")
        else -> Locale.ENGLISH
      }

    engine.language = chosenLocale
    engine.setSpeechRate(speechRate.coerceIn(0.6f, 1.5f))

    val spokenPhrase =
      if (chosenLocale == targetLocale || language == SoundboxLanguage.EN) {
        text
      } else {
        text
      }

    val params =
      Bundle().apply {
        putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, gain.coerceIn(0.1f, 1.0f))
      }

    val utteranceId = UUID.randomUUID().toString()
    val speakResult = engine.speak(spokenPhrase, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    if (speakResult == TextToSpeech.ERROR) {
      _isSpeaking.value = false
      abandonFocus()
    }
  }

  private fun playChimeBell(gain: Float) {
    try {
      val sampleRate = 22050
      val noteDurationMs = 150
      val samplesPerNote = (sampleRate * noteDurationMs) / 1000
      val totalSamples = samplesPerNote * 2
      val pcm = ShortArray(totalSamples)

      // Crisp merchant two-tone chime: E5 (659.25 Hz) -> A5 (880.0 Hz)
      val freqs = doubleArrayOf(659.25, 880.0)
      for (noteIdx in 0..1) {
        val freq = freqs[noteIdx]
        val offset = noteIdx * samplesPerNote
        for (i in 0 until samplesPerNote) {
          val t = i.toDouble() / sampleRate
          val attack = (i / (sampleRate * 0.008)).coerceAtMost(1.0)
          val decay = exp(-12.0 * t)
          val sample = sin(2.0 * PI * freq * t) * attack * decay * 0.45 * gain
          pcm[offset + i] = (sample * Short.MAX_VALUE).toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
      }

      val bufferSize = pcm.size * 2
      val track =
        AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_MEDIA)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .build(),
          )
          .setBufferSizeInBytes(bufferSize)
          .setTransferMode(AudioTrack.MODE_STATIC)
          .build()

      track.write(pcm, 0, pcm.size)
      track.play()
      Thread.sleep((noteDurationMs * 2 + 20).toLong())
      track.stop()
      track.release()
    } catch (_: Throwable) {
      // Ignore audio hardware limitations on headless test environments
    }
  }

  private fun triggerHapticPulse() {
    try {
      val vibrator =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
          vm?.defaultVibrator
        } else {
          @Suppress("DEPRECATION")
          context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        } ?: return

      if (!vibrator.hasVibrator()) return
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val timings = longArrayOf(0, 60, 70, 90)
        val amplitudes = intArrayOf(0, 180, 0, 230)
        vibrator.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
      } else {
        @Suppress("DEPRECATION")
        vibrator.vibrate(longArrayOf(0, 60, 70, 90), -1)
      }
    } catch (_: Throwable) {
    }
  }

  private fun requestAudioFocus() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val req =
          AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK)
            .setAudioAttributes(
              AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
            )
            .build()
        activeFocusRequest = req
        audioManager.requestAudioFocus(req)
      } else {
        @Suppress("DEPRECATION")
        audioManager.requestAudioFocus(
          null,
          AudioManager.STREAM_MUSIC,
          AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK,
        )
      }
    } catch (_: Throwable) {
    }
  }

  private fun abandonFocus() {
    try {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        activeFocusRequest?.let { audioManager.abandonAudioFocusRequest(it) }
        activeFocusRequest = null
      } else {
        @Suppress("DEPRECATION")
        audioManager.abandonAudioFocus(null)
      }
    } catch (_: Throwable) {
    }
  }

  fun shutdown() {
    stop()
    try {
      tts?.shutdown()
    } catch (_: Throwable) {
    }
  }
}
