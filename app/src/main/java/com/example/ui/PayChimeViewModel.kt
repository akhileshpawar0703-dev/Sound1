package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.PayChimeApplication
import com.example.data.PaymentEntity
import com.example.data.SoundboxSettings
import com.example.domain.CurrencyFormatter
import com.example.model.SoundboxLanguage
import com.example.model.SpeechSpeed
import com.example.model.SupportedUpiApps
import com.example.model.VolumeLevel
import com.example.service.InstalledUpiApp
import com.example.service.SystemReadinessStatus
import com.example.service.SystemStatusHelper
import com.example.service.UpiIntentResponse
import com.example.service.UpiTxnStatus
import java.util.Calendar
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

data class HourlyCollection(
  val hour24: Int,
  val label: String,
  val totalAmount: Double,
  val count: Int,
)

data class AppShareSlice(
  val appId: String,
  val appName: String,
  val totalAmount: Double,
  val count: Int,
  val percentage: Float,
  val colorHex: Long,
)

data class PayChimeUiState(
  val settings: SoundboxSettings = SoundboxSettings(),
  val payments: List<PaymentEntity> = emptyList(),
  val todayPayments: List<PaymentEntity> = emptyList(),
  val todayTotal: Double = 0.0,
  val allTimeTotal: Double = 0.0,
  val averageToday: Double = 0.0,
  val highestToday: Double = 0.0,
  val liveTodayCount: Int = 0,
  val demoTodayCount: Int = 0,
  val hourlyCollections: List<HourlyCollection> = emptyList(),
  val appBreakdown: List<AppShareSlice> = emptyList(),
  val isSpeaking: Boolean = false,
  val ttsReady: Boolean = false,
  val readiness: SystemReadinessStatus =
    SystemReadinessStatus(
      mediaVolumePercent = 100,
      installedUpiApps = emptyList(),
    ),
  val amountInput: String = "",
  val collectAmountInput: String = "",
  val selectedSimAppId: String = "gpay",
  val autoDemoEnabled: Boolean = false,
  val historySearchQuery: String = "",
  val historyAppFilter: String = "all",
) {
  val lastPayment: PaymentEntity?
    get() = payments.firstOrNull()

  val installedUpiApps: List<InstalledUpiApp>
    get() = readiness.installedUpiApps

  val filteredHistory: List<PaymentEntity>
    get() =
      payments.filter { item ->
        val matchesApp =
          when (historyAppFilter) {
            "all" -> true
            "live" -> !item.isSimulated
            "demo" -> item.isSimulated
            else -> item.appId == historyAppFilter
          }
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
  private val amountInputFlow = MutableStateFlow("")
  private val collectAmountInputFlow = MutableStateFlow("")
  private val selectedSimAppFlow = MutableStateFlow("gpay")
  private val autoDemoFlow = MutableStateFlow(false)
  private val historySearchFlow = MutableStateFlow("")
  private val historyFilterFlow = MutableStateFlow("all")

  private val _toastEvents = MutableSharedFlow<String>(extraBufferCapacity = 6)
  val toastEvents: SharedFlow<String> = _toastEvents.asSharedFlow()

  private var autoDemoJob: Job? = null
  private var rushBurstJob: Job? = null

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
      "Rohan Kulkarni",
      "Meera Reddy",
    )

  private val sampleAmounts =
    listOf(15.0, 25.0, 45.0, 60.0, 100.0, 150.0, 240.0, 499.0, 850.0, 1200.0, 2500.0)

  val uiState: StateFlow<PayChimeUiState> =
    combine(
      settingsRepository.settings,
      paymentRepository.payments,
      announcer.isSpeaking,
      announcer.ttsReady,
      readinessFlow,
      amountInputFlow,
      collectAmountInputFlow,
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
      val amountInput = values[5] as String
      val collectAmountInput = values[6] as String
      val selectedSimApp = values[7] as String
      val autoDemo = values[8] as Boolean
      val search = values[9] as String
      val filter = values[10] as String

      val now = System.currentTimeMillis()
      val todayList = payments.filter { CurrencyFormatter.isToday(it.timestampMillis, now) }
      val todaySum = todayList.sumOf { it.amount }
      val allTimeSum = payments.sumOf { it.amount }
      val avg = if (todayList.isNotEmpty()) todaySum / todayList.size else 0.0
      val max = todayList.maxOfOrNull { it.amount } ?: 0.0
      val liveCount = todayList.count { !it.isSimulated }
      val demoCount = todayList.count { it.isSimulated }

      PayChimeUiState(
        settings = settings,
        payments = payments,
        todayPayments = todayList,
        todayTotal = todaySum,
        allTimeTotal = allTimeSum,
        averageToday = avg,
        highestToday = max,
        liveTodayCount = liveCount,
        demoTodayCount = demoCount,
        hourlyCollections = buildHourlyCollections(todayList, now),
        appBreakdown = buildAppBreakdown(todayList),
        isSpeaking = isSpeaking,
        ttsReady = ttsReady,
        readiness = readiness,
        amountInput = amountInput,
        collectAmountInput = collectAmountInput,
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
    readinessFlow.value = SystemStatusHelper.checkReadiness(getApplication())
    app.syncBackgroundServiceState()
  }

  fun onAmountInputChanged(raw: String) {
    amountInputFlow.value = sanitizeDecimalInput(raw)
  }

  fun onCollectAmountChanged(raw: String) {
    collectAmountInputFlow.value = sanitizeDecimalInput(raw)
  }

  private fun sanitizeDecimalInput(raw: String): String =
    buildString {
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

  fun setQuickAmount(value: Int) {
    amountInputFlow.value = value.toString()
  }

  fun setCollectQuickAmount(value: Int) {
    collectAmountInputFlow.value = value.toString()
  }

  fun selectSimApp(appId: String) {
    selectedSimAppFlow.value = appId
  }

  fun simulatePayment() {
    val parsed = amountInputFlow.value.toDoubleOrNull()
    val rounded = parsed?.let { ((it * 100.0).roundToLong()) / 100.0 }
    if (rounded == null || rounded < 1.0 || rounded > 100_000.0) {
      _toastEvents.tryEmit("Enter an amount between ₹1 and ₹1,00,000.")
      return
    }
    recordAndAnnounce(
      amount = rounded,
      appId = selectedSimAppFlow.value,
      isSimulated = true,
    )
  }

  fun recordQrCounterPayment(amountRaw: String, appId: String = "random") {
    val parsed = amountRaw.toDoubleOrNull()
    val rounded = parsed?.let { ((it * 100.0).roundToLong()) / 100.0 }
    if (rounded == null || rounded < 1.0 || rounded > 100_000.0) {
      _toastEvents.tryEmit("Enter the received ₹ amount first.")
      return
    }
    recordAndAnnounce(
      amount = rounded,
      appId = appId,
      isSimulated = false,
      customPayer = "Counter QR Customer",
    )
    collectAmountInputFlow.value = ""
  }

  fun handleRealUpiIntentResult(
    amount: Double,
    appLabel: String,
    appId: String,
    response: UpiIntentResponse,
  ) {
    when (response.status) {
      UpiTxnStatus.SUCCESS -> {
        recordAndAnnounce(
          amount = amount,
          appId = appId,
          isSimulated = false,
          customPayer = "UPI Collect (${response.txnId?.takeLast(6) ?: "Verified"})",
          customAppName = appLabel,
        )
      }
      UpiTxnStatus.SUBMITTED -> {
        _toastEvents.tryEmit("Payment submitted/pending in $appLabel. Check your UPI app for confirmation.")
      }
      UpiTxnStatus.FAILURE -> {
        _toastEvents.tryEmit("UPI payment failed in $appLabel.")
      }
      UpiTxnStatus.CANCELLED -> {
        _toastEvents.tryEmit("UPI payment cancelled.")
      }
    }
  }

  private fun recordAndAnnounce(
    amount: Double,
    appId: String,
    isSimulated: Boolean,
    customPayer: String? = null,
    customAppName: String? = null,
  ) {
    val targetApp =
      if (appId == "random") {
        SupportedUpiApps.knownApps.take(5).random()
      } else {
        SupportedUpiApps.findById(appId) ?: SupportedUpiApps.knownApps.first()
      }
    val payer = customPayer ?: samplePayers.random()
    val firstName = payer.substringBefore(" ").lowercase().filter { it.isLetterOrDigit() }.ifBlank { "user" }
    val handle = "$firstName${Random.nextInt(10, 99)}@${targetApp.id}"

    viewModelScope.launch {
      paymentRepository.recordPayment(
        PaymentEntity(
          amount = amount,
          payerName = payer,
          upiHandle = handle,
          appId = targetApp.id,
          appName = customAppName ?: targetApp.displayName,
          isSimulated = isSimulated,
          timestampMillis = System.currentTimeMillis(),
        ),
      )
      announceIfUnmuted(amount)
    }
  }

  private fun announceIfUnmuted(amount: Double) {
    val s = uiState.value.settings
    if (!s.isMuted) {
      announcer.announcePayment(
        amount = amount,
        language = s.language,
        volume = s.volumeLevel,
        speechRate = s.speechSpeed.rate,
        chimeEnabled = s.chimeEnabled,
        vibrateEnabled = s.vibrateEnabled,
      )
    } else {
      _toastEvents.tryEmit("Payment saved (Soundbox is muted).")
    }
  }

  fun loadSampleShopDay() {
    viewModelScope.launch {
      val now = System.currentTimeMillis()
      val cal = Calendar.getInstance().apply { timeInMillis = now }
      val currentHour = cal.get(Calendar.HOUR_OF_DAY).coerceAtLeast(10)

      val templates =
        listOf(
          Triple(60.0, "gpay", "Rahul Sharma"),
          Triple(120.0, "phonepe", "Priya Patel"),
          Triple(45.0, "paytm", "Amit Verma"),
          Triple(250.0, "gpay", "Sneha Iyer"),
          Triple(499.0, "bhim", "Irfan Khan"),
          Triple(180.0, "phonepe", "Anjali Gupta"),
          Triple(850.0, "gpay", "Karan Singh"),
          Triple(95.0, "amazon_pay", "Divya Nair"),
          Triple(320.0, "paytm", "Vikram Rao"),
          Triple(1200.0, "phonepe", "Neha Joshi"),
          Triple(150.0, "cred", "Rohan Kulkarni"),
          Triple(420.0, "gpay", "Meera Reddy"),
        )

      templates.forEachIndexed { idx, (amt, appId, payer) ->
        val appInfo = SupportedUpiApps.findById(appId) ?: SupportedUpiApps.knownApps.first()
        val hoursAgo = ((templates.size - 1 - idx) / 2).coerceAtMost((currentHour - 8).coerceAtLeast(1))
        val ts =
          now - (hoursAgo * 3_600_000L) - ((idx % 2) * 1_100_000L)
        paymentRepository.recordPayment(
          PaymentEntity(
            amount = amt,
            payerName = payer,
            upiHandle = "${payer.substringBefore(" ").lowercase()}${12 + idx}@${appInfo.id}",
            appId = appInfo.id,
            appName = appInfo.displayName,
            isSimulated = true,
            timestampMillis = ts,
          ),
        )
      }
      _toastEvents.tryEmit("Loaded 12 sample UPI payments across today's hours.")
      announceIfUnmuted(templates.last().first)
    }
  }

  fun runRushHourBurst() {
    rushBurstJob?.cancel()
    rushBurstJob =
      viewModelScope.launch {
        _toastEvents.tryEmit("Rush-Hour Burst started (3 live announcements)…")
        val burst = listOf(120.0 to "gpay", 450.0 to "phonepe", 75.0 to "paytm")
        for ((idx, pair) in burst.withIndex()) {
          if (!isActive) break
          recordAndAnnounce(amount = pair.first, appId = pair.second, isSimulated = true)
          if (idx < burst.lastIndex) delay(3_400L)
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
      speechRate = s.speechSpeed.rate,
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
      speechRate = s.speechSpeed.rate,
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

  fun updateMerchantUpiId(upiId: String) {
    val cleanUpi = upiId.trim()
    if (!cleanUpi.contains("@") || cleanUpi.length < 5) {
      _toastEvents.tryEmit("Enter a valid Merchant UPI ID (e.g. yourshop@okaxis).")
      return
    }
    viewModelScope.launch {
      settingsRepository.updateMerchantUpiId(cleanUpi)
      _toastEvents.tryEmit("Merchant UPI ID saved.")
    }
  }

  fun completeShopSetup(storeName: String, merchantUpiId: String) {
    val cleanUpi = merchantUpiId.trim()
    if (!cleanUpi.contains("@") || cleanUpi.length < 5) {
      _toastEvents.tryEmit("Enter a valid Merchant UPI ID (e.g. yourshop@okaxis).")
      return
    }
    toggleAutoDemo(false)
    viewModelScope.launch {
      settingsRepository.updateStoreName(storeName)
      settingsRepository.updateMerchantUpiId(cleanUpi)
      settingsRepository.setSetupComplete(true)
      _toastEvents.tryEmit("Shop setup complete! Demo controls hidden on Soundbox.")
    }
  }

  fun setSetupComplete(completed: Boolean) {
    if (completed) {
      toggleAutoDemo(false)
    }
    viewModelScope.launch {
      settingsRepository.setSetupComplete(completed)
    }
  }

  fun setAutoListenEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setAutoListenEnabled(enabled) }
  }

  fun setAutoBankSmsEnabled(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setAutoBankSmsEnabled(enabled) }
  }

  fun setAutoBackgroundEnabled(enabled: Boolean) {
    viewModelScope.launch {
      settingsRepository.setAutoBackgroundEnabled(enabled)
      app.syncBackgroundServiceState(uiState.value.settings.copy(autoBackgroundEnabled = enabled))
    }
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

  fun setSpeechSpeed(speed: SpeechSpeed) {
    viewModelScope.launch { settingsRepository.setSpeechSpeed(speed) }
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

  fun setDemoRushHour(enabled: Boolean) {
    viewModelScope.launch { settingsRepository.setDemoRushHour(enabled) }
    if (autoDemoFlow.value) {
      toggleAutoDemo(true)
    }
  }

  fun toggleAutoDemo(enabled: Boolean) {
    autoDemoFlow.value = enabled
    autoDemoJob?.cancel()
    if (enabled) {
      autoDemoJob =
        viewModelScope.launch {
          while (isActive) {
            val isFast = uiState.value.settings.demoRushHour
            val waitMs = if (isFast) Random.nextLong(3_200L, 5_200L) else Random.nextLong(6_500L, 10_500L)
            delay(waitMs)
            if (!isActive) break
            recordAndAnnounce(amount = sampleAmounts.random(), appId = "random", isSimulated = true)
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

  fun buildDailySummaryShareText(): String {
    val state = uiState.value
    val sb = StringBuilder()
    sb.appendLine("${state.settings.storeName} — PayChime Daily Report")
    sb.appendLine("Today's Collection: ${CurrencyFormatter.formatInr(state.todayTotal)}")
    sb.appendLine("Total Payments: ${state.todayPayments.size}")
    sb.appendLine("Average Ticket: ${CurrencyFormatter.formatInr(state.averageToday)}")
    if (state.appBreakdown.isNotEmpty()) {
      sb.appendLine("\nBy UPI App:")
      state.appBreakdown.forEach { slice ->
        sb.appendLine("• ${slice.appName}: ${CurrencyFormatter.formatInr(slice.totalAmount)} (${slice.count})")
      }
    }
    return sb.toString().trim()
  }

  private fun buildHourlyCollections(
    todayPayments: List<PaymentEntity>,
    nowMillis: Long,
  ): List<HourlyCollection> {
    if (todayPayments.isEmpty()) return emptyList()
    val currentCal = Calendar.getInstance().apply { timeInMillis = nowMillis }
    val currentHour = currentCal.get(Calendar.HOUR_OF_DAY)
    val earliestPaymentHour =
      todayPayments.minOf { tsItem ->
        Calendar.getInstance().apply { timeInMillis = tsItem.timestampMillis }.get(Calendar.HOUR_OF_DAY)
      }
    val startHour = minOf(earliestPaymentHour, (currentHour - 5).coerceAtLeast(8))
    val endHour = maxOf(currentHour, startHour + 5).coerceAtMost(23)

    val byHour =
      todayPayments.groupBy { item ->
        Calendar.getInstance().apply { timeInMillis = item.timestampMillis }.get(Calendar.HOUR_OF_DAY)
      }

    return (startHour..endHour).map { hr ->
      val list = byHour[hr].orEmpty()
      val label =
        when {
          hr == 0 -> "12a"
          hr < 12 -> "${hr}a"
          hr == 12 -> "12p"
          else -> "${hr - 12}p"
        }
      HourlyCollection(
        hour24 = hr,
        label = label,
        totalAmount = list.sumOf { it.amount },
        count = list.size,
      )
    }
  }

  private fun buildAppBreakdown(todayPayments: List<PaymentEntity>): List<AppShareSlice> {
    if (todayPayments.isEmpty()) return emptyList()
    val grandTotal = todayPayments.sumOf { it.amount }.coerceAtLeast(1.0)
    return todayPayments
      .groupBy { it.appId }
      .map { (appId, items) ->
        val known = SupportedUpiApps.findById(appId)
        val sum = items.sumOf { it.amount }
        AppShareSlice(
          appId = appId,
          appName = items.first().appName,
          totalAmount = sum,
          count = items.size,
          percentage = ((sum / grandTotal) * 100.0).toFloat(),
          colorHex = known?.brandColorHex ?: 0xFF0B7A5C,
        )
      }
      .sortedByDescending { it.totalAmount }
  }

  override fun onCleared() {
    autoDemoJob?.cancel()
    rushBurstJob?.cancel()
    super.onCleared()
  }
}
