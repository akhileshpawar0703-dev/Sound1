package com.example.ui

import android.app.Application
import android.content.Context
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PayChimeApplication
import com.example.data.PaymentEntity
import com.example.data.SoundboxSettings
import com.example.domain.CurrencyFormatter
import com.example.model.SoundboxLanguage
import com.example.model.SupportedUpiApps
import com.example.model.VolumeLevel
import com.example.service.SoundboxForegroundService
import com.example.service.SystemReadinessStatus
import com.example.service.SystemStatusHelper
import kotlin.math.roundToLong
import kotlin.random.Random
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PayChimeUiState(
  val settings: SoundboxSettings = SoundboxSettings(),
  val payments: List<PaymentEntity> = emptyList(),
  val todayPayments: List<PaymentEntity> = emptyList(),
  val todayTotal: Double = 0.0,
  val isSpeaking: Boolean = false,
  val ttsReady: Boolean = false,
  val readiness: SystemReadinessStatus =
    SystemReadinessStatus(
      notificationAccessGranted = false,
      batteryUnrestricted = false,
      mediaVolumePercent = 100,
    ),
  val installedAppIds: Set<String> = emptySet(),
  val amountInput: String = "",
  val selectedSimAppId: String = "gpay",
  val autoDemoEnabled: Boolean = false,
  val historySearchQuery: String = "",
  val historyAppFilter: String = "all",
) {
  val lastPayment: PaymentEntity?
    get() = payments.firstOrNull()

  val filteredHistory: List<PaymentEntity>
    get() =
      payments.filter { item ->
        val matchesApp =
          historyAppFilter == "all" || item.appId == historyAppFilter
        val q = historySearchQuery.trim()
        val matchesQuery =
          q.isEmpty() ||
            item.payerName.contains(q, ignoreCase = true) ||
            item.upiHandle.contains(q, ignoreCase = true) ||
            item.appName.contains(q, ignoreCase = true) ||
            CurrencyFormatter.formatInr(item.amount).contains(q, ignoreCase = true)
        matchesApp && matchesQuery
      }
}

class PayChimeViewModel(application: Application) : AndroidViewModel(application) {

  private val app = application as PayChimeApplication
  private val paymentRepository = app.paymentRepository
  private val settingsRepository = app.settingsRepository
  private val announcer = app.soundboxAnnouncer

  private val readinessFlow = MutableStateFlow(SystemStatusHelper.checkReadiness(application))
  private val installedAppsFlow = MutableStateFlow(detectInstalledApps(application))
  private val amountInputFlow = MutableStateFlow("")
  private val selectedSimAppFlow = MutableStateFlow("gpay")
  private val autoDemoFlow = MutableStateFlow(false)
  private val historySearchFlow = MutableStateFlow("")
  private val historyFilterFlow = MutableStateFlow("all")

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
  val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

  private var autoDemoJob: Job? = null

  private val samplePayers =
    listOf(
      "Rahul Sharma",
      "Priya Patel",
      "Amit Verma",
      "Sneha Iyer",
      "Irfan Khan",
      "Anjali Gupta",
      "Karan Singh",
      "Divya Nair",
      "Vikram Rao",
      "Neha Joshi",
    )

  private val sampleAmounts = listOf(10.0, 20.0, 45.0, 60.0, 100.0, 150.0, 250.0, 499.0, 1200.0, 2500.0)

  val uiState: StateFlow<PayChimeUiState> =
    combine(
      settingsRepository.settings,
      paymentRepository.payments,
      announcer.isSpeaking,
      announcer.ttsReady,
      readinessFlow,
      installedAppsFlow,
      amountInputFlow,
      selectedSimAppFlow,
      autoDemoFlow,
      historySearchFlow,
      historyFilterFlow,
    ) { values ->
      val settings = values[0] as SoundboxSettings
      @Suppress("UNCHECKED_CAST")
      val payments = values[1] as List<PaymentEntity>
      val isSpeaking = values[2] as Boolean
      val ttsReady = values[3] as Boolean
      val readiness = values[4] as SystemReadinessStatus
      @Suppress("UNCHECKED_CAST")
      val installedApps = values[5] as Set<String>
      val amountInput = values[6] as String
      val selectedSimApp = values[7] as String
      val autoDemo = values[8] as Boolean
      val search = values[9] as String
      val filter = values[10] as String

      val now = System.currentTimeMillis()
      val todayList = payments.filter { CurrencyFormatter.isToday(it.timestampMillis, now) }
      val todaySum = todayList.sumOf { it.amount }

      PayChimeUiState(
        settings = settings,
        payments = payments,
        todayPayments = todayList,
        todayTotal = todaySum,
        isSpeaking = isSpeaking,
        ttsReady = ttsReady,
        readiness = readiness,
        installedAppIds = installedApps,
        amountInput = amountInput,
        selectedSimAppId = selectedSimApp,
        autoDemoEnabled = autoDemo,
        historySearchQuery = search,
        historyAppFilter = filter,
      )
    }.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = PayChimeUiState(),
    )

  fun refreshSystemStatus() {
    val ctx = getApplication<Application>()
    readinessFlow.value = SystemStatusHelper.checkReadiness(ctx)
    installedAppsFlow.value = detectInstalledApps(ctx)
  }

  fun onAmountInputChanged(raw: String) {
    val sanitized = buildString {
      var dotSeen = false
      for (ch in raw) {
        if (ch.isDigit()) {
          append(ch)
        } else if (ch == '.' && !dotSeen) {
          dotSeen = true
          append(ch)
        }
      }
    }.take(9)
    amountInputFlow.value = sanitized
  }

  fun setQuickAmount(value: Int) {
    amountInputFlow.value = value.toString()
  }

  fun selectSimApp(appId: String) {
    selectedSimAppFlow.value = appId
  }

  fun simulatePayment() {
    val raw = amountInputFlow.value
    val parsed = raw.toDoubleOrNull()
    val rounded = parsed?.let { ((it * 100.0).roundToLong()) / 100.0 }
    if (rounded == null || rounded < 1.0 || rounded > 100_000.0) {
      _toastEvents.tryEmit("Enter an amount between ₹1 and ₹1,00,000.")
      return
    }
    recordAndAnnounceSimulated(rounded, selectedSimAppFlow.value)
  }

  private fun recordAndAnnounceSimulated(amount: Double, simAppId: String) {
    val simApp =
      if (simAppId == "random") {
        SupportedUpiApps.knownApps.take(4).random()
      } else {
        SupportedUpiApps.findById(simAppId) ?: SupportedUpiApps.knownApps.first()
      }
    val payer = samplePayers.random()
    val firstName = payer.substringBefore(" ").lowercase()
    val handle = "$firstName${Random.nextInt(10, 99)}@${simApp.id}"

    viewModelScope.launch {
      paymentRepository.recordPayment(
        PaymentEntity(
          amount = amount,
          payerName = payer,
          upiHandle = handle,
          appId = simApp.id,
          appName = simApp.displayName,
          isSimulated = true,
          timestampMillis = System.currentTimeMillis(),
        ),
      )
      val s = uiState.value.settings
      if (!s.isMuted) {
        announcer.announcePayment(
          amount = amount,
          language = s.language,
          volume = s.volumeLevel,
          chimeEnabled = s.chimeEnabled,
          vibrateEnabled = s.vibrateEnabled,
        )
      } else {
        _toastEvents.tryEmit("Recorded (Soundbox is muted).")
      }
    }
  }

  fun replayLast() {
    val last = uiState.value.lastPayment
    if (last == null) {
      _toastEvents.tryEmit("No payment to replay yet.")
      return
    }
    replayPayment(last)
  }

  fun replayPayment(payment: PaymentEntity) {
    val s = uiState.value.settings
    if (s.isMuted) {
      _toastEvents.tryEmit("Unmute soundbox to replay voice alerts.")
      return
    }
    announcer.announcePayment(
      amount = payment.amount,
      language = s.language,
      volume = s.volumeLevel,
      chimeEnabled = s.chimeEnabled,
      vibrateEnabled = s.vibrateEnabled,
    )
  }

  fun testVoice() {
    val s = uiState.value.settings
    if (s.isMuted) {
      _toastEvents.tryEmit("Soundbox is muted. Unmute to test voice.")
      return
    }
    announcer.announcePayment(
      amount = 125.0,
      language = s.language,
      volume = s.volumeLevel,
      chimeEnabled = s.chimeEnabled,
      vibrateEnabled = s.vibrateEnabled,
    )
  }

  fun toggleMute() {
    val next = !uiState.value.settings.isMuted
    if (next) announcer.stop()
    viewModelScope.launch { settingsRepository.setMuted(next) }
  }

  fun updateStoreName(name: String) {
    viewModelScope.launch { settingsRepository.updateStoreName(name) }
  }

  fun setLanguage(language: SoundboxLanguage) {
    viewModelScope.launch {
      settingsRepository.setLanguage(language)
      if (!announcer.isLanguageAvailable(language) && language != SoundboxLanguage.EN) {
        _toastEvents.tryEmit("If ${language.displayName} voice isn't installed, check System Voice Data in Settings.")
      }
    }
  }

  fun setVolumeLevel(level: VolumeLevel) {
    viewModelScope.launch { settingsRepository.setVolumeLevel(level) }
  }

  fun setChimeEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setChimeEnabled(enabled) }
  }

  fun setVibrateEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setVibrateEnabled(enabled) }
  }

  fun setKeepScreenAwake(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setKeepScreenAwake(enabled) }
  }

  fun setCounterModeEnabled(enabled: Boolean) {
    val ctx = getApplication<Application>()
    viewModelScope.launch {
      settingsRepository.setCounterModeEnabled(enabled)
      if (enabled) {
        SoundboxForegroundService.start(ctx, uiState.value.settings.storeName)
      } else {
        SoundboxForegroundService.stop(ctx)
      }
    }
  }

  fun setAllowOtherUpiApps(allow: Boolean) {
    viewModelScope.launch { settingsRepository.setAllowOtherUpiApps(allow) }
  }

  fun toggleKnownApp(appId: String, enabled: Boolean) {
    viewModelScope.launch { settingsRepository.toggleKnownApp(appId, enabled) }
  }

  fun toggleAutoDemo(enabled: Boolean) {
    autoDemoFlow.value = enabled
    autoDemoJob?.cancel()
    if (enabled) {
      autoDemoJob =
        viewModelScope.launch {
          while (isActive) {
            delay(Random.nextLong(6_500L, 11_000L))
            if (!isActive) break
            val amt = sampleAmounts.random()
            recordAndAnnounceSimulated(amt, "random")
          }
        }
    }
  }

  fun setHistorySearch(query: String) {
    historySearchFlow.value = query
  }

  fun setHistoryAppFilter(appId: String) {
    historyFilterFlow.value = appId
  }

  fun deletePayment(id: Long) {
    viewModelScope.launch { paymentRepository.deletePayment(id) }
  }

  fun clearHistory() {
    viewModelScope.launch {
      paymentRepository.clearAllPayments()
      _toastEvents.tryEmit("Payment history cleared.")
    }
  }

  private fun detectInstalledApps(context: Context): Set<String> =
    SupportedUpiApps.knownApps
      .filter { SupportedUpiApps.isInstalled(context, it) }
      .map { it.id }
      .toSet()

  override fun onCleared() {
    autoDemoJob?.cancel()
    super.onCleared()
  }
}
