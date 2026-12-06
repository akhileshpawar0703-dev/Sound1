package com.example.domain

import com.example.model.SupportedUpiApps
import java.util.Locale
import kotlin.math.roundToLong

data class ParsedUpiNotification(
  val amount: Double,
  val payerName: String,
  val appId: String,
  val appName: String,
  val rawSummary: String,
)

object UpiNotificationParser {

  private val smsAndBankPackages =
    mapOf(
      "com.google.android.apps.messaging" to ("bank_sms" to "Bank SMS"),
      "com.samsung.android.messaging" to ("bank_sms" to "Bank SMS"),
      "com.android.mms" to ("bank_sms" to "Bank SMS"),
      "com.oneplus.mms" to ("bank_sms" to "Bank SMS"),
      "com.miui.mms" to ("bank_sms" to "Bank SMS"),
      "com.truecaller" to ("bank_sms" to "Bank SMS"),
      "com.sbi.lotusintouch" to ("sbi_yono" to "SBI YONO"),
      "com.sbi.SBIFreedomPlus" to ("sbi_yono" to "SBI YONO"),
      "com.csam.icici.bank.imobile" to ("icici" to "iMobile Pay"),
      "com.snapwork.hdfc" to ("hdfc" to "HDFC Bank"),
      "com.axis.mobile" to ("axis" to "Axis Mobile"),
      "com.msf.kbank.mobile" to ("kotak" to "Kotak Bank"),
      "com.bob.bobworld" to ("bob" to "bob World"),
      "com.freecharge.android" to ("freecharge" to "Freecharge"),
      "com.myairtelapp" to ("airtel" to "Airtel Thanks"),
    )

  private val negativeKeywords =
    listOf(
      "paid to ",
      "sent to ",
      "you paid",
      "you sent",
      "debited",
      "withdrawn",
      "spent",
      "transferred to",
      "payment to ",
      "autopay",
      "auto-pay",
      "mandate",
      "emi ",
      "bill due",
      "due on",
      "requested",
      "requesting",
      "collect request",
      "approve",
      "declined",
      "decline",
      "failed",
      "unsuccessful",
      "expired",
      "pending",
      "cashback",
      "scratch card",
      "reward",
      "win up to",
      "upto ₹",
      "upto rs",
      "up to ₹",
      "up to rs",
      "win ₹",
      "get ₹",
      "flat ₹",
      "offer",
      "loan",
      "otp",
      "verification code",
    )

  private val positiveKeywords =
    listOf(
      "paid you",
      "sent you",
      "has paid",
      "received",
      "credited",
      "deposited",
      "money received",
      "payment received",
      "credit alert",
      "added to your",
      "settled",
    )

  private val currencyAmountRegex =
    Regex(
      """(?:₹|rs\.?|inr)\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)""",
      RegexOption.IGNORE_CASE,
    )

  private val suffixAmountRegex =
    Regex(
      """\b([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]+(?:\.[0-9]{1,2})?)\s*(?:rupees|rs\.?|inr)\b""",
      RegexOption.IGNORE_CASE,
    )

  private val paidYouPayerRegex =
    Regex(
      """^([A-Za-z][A-Za-z .]{1,34}?)\s+(?:paid you|sent you|has paid)\b""",
      RegexOption.IGNORE_CASE,
    )

  private val fromPayerRegex =
    Regex(
      """\b(?:from|by)\s+([A-Za-z][A-Za-z .]{1,34}?)(?:\s+(?:on|via|through|using|upi|ref|utr|at|for|to)\b|[.,!]|$)""",
      RegexOption.IGNORE_CASE,
    )

  private val genericTitles =
    setOf(
      "payment received",
      "money received",
      "upi payment",
      "transaction alert",
      "credit alert",
      "google pay",
      "phonepe",
      "phonepe business",
      "paytm",
      "paytm for business",
      "bhim",
      "amazon pay",
      "cred",
      "whatsapp",
      "messages",
    )

  fun parse(
    packageName: String,
    title: String?,
    body: String?,
    allowBankSms: Boolean = true,
  ): ParsedUpiNotification? {
    val cleanTitle = title?.trim().orEmpty()
    val cleanBody = body?.trim().orEmpty()
    val combined = listOf(cleanTitle, cleanBody).filter { it.isNotBlank() }.joinToString(" ")
    if (combined.isBlank()) return null

    val lower = combined.lowercase(Locale.ROOT)

    val knownUpiApp = SupportedUpiApps.findByPackage(packageName)
    val bankOrSmsApp = smsAndBankPackages[packageName]
    val isSmsPackage = bankOrSmsApp?.first == "bank_sms"
    if (isSmsPackage && !allowBankSms) return null

    val mentionsUpi =
      lower.contains("upi") ||
        lower.contains("vpa") ||
        lower.contains("@ok") ||
        lower.contains("@ybl") ||
        lower.contains("@ibl") ||
        lower.contains("@paytm") ||
        lower.contains("@axl") ||
        lower.contains("paid you") ||
        lower.contains("money received") ||
        lower.contains("payment received")

    val appPair: Pair<String, String> =
      when {
        knownUpiApp != null -> knownUpiApp.id to knownUpiApp.displayName
        bankOrSmsApp != null -> {
          // For SMS or bank notifications, require UPI or explicit bank credit phrasing
          if (!mentionsUpi && !lower.contains("credited")) return null
          bankOrSmsApp
        }
        mentionsUpi -> SupportedUpiApps.OTHER_UPI_ID to "UPI App"
        else -> return null
      }

    // Reject debits, requests, OTPs, and promotional notifications
    if (negativeKeywords.any { lower.contains(it) }) {
      return null
    }

    // Require an incoming/credit signal
    val hasPositiveSignal =
      positiveKeywords.any { lower.contains(it) } ||
        Regex("""\bcr\.?\b""", RegexOption.IGNORE_CASE).containsMatchIn(lower)
    if (!hasPositiveSignal) {
      return null
    }

    val amount = extractAmount(combined) ?: return null
    if (amount < 1.0 || amount > 500_000.0) return null

    val payerName = extractPayerName(cleanTitle, cleanBody, isSmsOrBank = bankOrSmsApp != null)

    return ParsedUpiNotification(
      amount = amount,
      payerName = payerName,
      appId = appPair.first,
      appName = appPair.second,
      rawSummary = combined.take(160),
    )
  }

  private fun extractAmount(text: String): Double? {
    val match = currencyAmountRegex.find(text) ?: suffixAmountRegex.find(text) ?: return null
    val numeric = match.groupValues.getOrNull(1)?.replace(",", "") ?: return null
    val parsed = numeric.toDoubleOrNull() ?: return null
    return (parsed * 100.0).roundToLong() / 100.0
  }

  private fun extractPayerName(
    title: String,
    body: String,
    isSmsOrBank: Boolean,
  ): String {
    for (segment in listOf(body, title)) {
      if (segment.isBlank()) continue
      paidYouPayerRegex.find(segment)?.groupValues?.getOrNull(1)?.trim()?.let { candidate ->
        if (isValidPayerCandidate(candidate)) return formatName(candidate)
      }
      fromPayerRegex.find(segment)?.groupValues?.getOrNull(1)?.trim()?.let { candidate ->
        if (isValidPayerCandidate(candidate)) return formatName(candidate)
      }
    }

    if (
      !isSmsOrBank &&
        title.length in 3..34 &&
        !title.any { it.isDigit() } &&
        title.lowercase(Locale.ROOT) !in genericTitles
    ) {
      return formatName(title)
    }

    return if (isSmsOrBank) "Bank UPI Credit" else "UPI Customer"
  }

  private fun isValidPayerCandidate(candidate: String): Boolean {
    val lower = candidate.lowercase(Locale.ROOT).trim()
    if (lower.length < 2) return false
    if (lower in genericTitles) return false
    if (lower.startsWith("your ") || lower == "upi" || lower == "bank") return false
    return true
  }

  private fun formatName(raw: String): String =
    raw
      .trim()
      .split(Regex("\\s+"))
      .take(3)
      .joinToString(" ") { word ->
        word.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.ROOT) else it.toString() }
      }
}
