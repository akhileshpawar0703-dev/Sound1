package com.example.domain

import com.example.model.SupportedUpiApps
import java.util.Locale

data class ParsedUpiPayment(
  val amount: Double,
  val payerName: String,
  val upiHandle: String,
  val appId: String,
  val appName: String,
)

object UpiNotificationParser {

  private val amountRegex =
    Regex("""(?:₹|rs\.?|inr)\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)

  private val fallbackAmountRegex =
    Regex("""(?:received|credited|paid you|sent you)\s+(?:₹|rs\.?|inr)?\s*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)

  private val upiIdRegex =
    Regex("""\b([a-zA-Z0-9._-]{2,64}@[a-zA-Z0-9.-]{2,32})\b""")

  private val paidYouPattern =
    Regex("""^(.+?)\s+(?:paid you|has paid you|sent you|sent money)\b""", RegexOption.IGNORE_CASE)

  private val receivedFromPattern =
    Regex("""(?:received|credited|payment(?: of)?).*?\bfrom\s+([A-Za-z][A-Za-z0-9 .]{1,40}?)(?:\s+(?:via|on|to|for|upi|ref|in|\(|₹|rs|inr|$))""", RegexOption.IGNORE_CASE)

  private val receivedFromSimplePattern =
    Regex("""\bfrom\s+([A-Za-z][A-Za-z0-9 .]{1,36})$""", RegexOption.IGNORE_CASE)

  private val excludedKeywords =
    listOf(
      "you paid",
      "you sent",
      "debited",
      "debit ",
      "sent to ",
      "paid to ",
      "payment failed",
      "declined",
      "unsuccessful",
      "pending",
      "requested",
      "requesting",
      "collect request",
      "mandate",
      "autopay",
      "otp",
      "one time password",
      "verification code",
      "cashback offer",
      "scratch card",
      "win up to",
      "expires",
      "reminder",
      "due date",
      "bill due",
    )

  private val incomingKeywords =
    listOf(
      "paid you",
      "has paid you",
      "sent you",
      "received",
      "credited",
      "deposited",
      "money received",
      "payment received",
      "upi credit",
      "cr.",
      "प्राप्त",
      "मिळाले",
    )

  fun parse(
    packageName: String,
    title: String?,
    text: String?,
    bigText: String? = null,
    subText: String? = null,
    enabledKnownAppIds: Set<String>? = null,
    allowOtherApps: Boolean = true,
  ): ParsedUpiPayment? {
    val cleanTitle = title?.trim().orEmpty()
    val cleanBody = (bigText?.takeIf { it.isNotBlank() } ?: text)?.trim().orEmpty()
    val combined = listOf(cleanTitle, cleanBody, subText?.trim().orEmpty())
      .filter { it.isNotBlank() }
      .joinToString(" • ")

    if (combined.isBlank()) return null

    val knownApp = SupportedUpiApps.findByPackage(packageName)
    if (knownApp != null) {
      if (enabledKnownAppIds != null && knownApp.id !in enabledKnownAppIds) {
        return null
      }
    } else {
      if (!allowOtherApps) return null
      // For unknown packages, require both a UPI/bank context AND incoming keyword
      val lowerPkg = packageName.lowercase(Locale.ROOT)
      val lowerCombined = combined.lowercase(Locale.ROOT)
      val looksFinancial =
        lowerPkg.contains("upi") ||
          lowerPkg.contains("bank") ||
          lowerPkg.contains("pay") ||
          lowerPkg.contains("fin") ||
          lowerCombined.contains("upi") ||
          lowerCombined.contains("a/c") ||
          lowerCombined.contains("acct") ||
          lowerCombined.contains("account")
      if (!looksFinancial) return null
    }

    val lower = combined.lowercase(Locale.ROOT)
    if (excludedKeywords.any { lower.contains(it) }) {
      return null
    }

    if (incomingKeywords.none { lower.contains(it) }) {
      return null
    }

    val amountMatch = amountRegex.find(combined) ?: fallbackAmountRegex.find(combined) ?: return null
    val numericStr = amountMatch.groupValues[1].replace(",", "")
    val amount = numericStr.toDoubleOrNull() ?: return null
    if (amount < 1.0 || amount > 500_000.0) return null

    val upiHandle = upiIdRegex.find(combined)?.groupValues?.get(1)
      ?: "${knownApp?.id ?: "upi"}@upi"

    val payerName = extractPayerName(cleanTitle, cleanBody, knownApp?.displayName)

    return ParsedUpiPayment(
      amount = amount,
      payerName = payerName,
      upiHandle = upiHandle,
      appId = knownApp?.id ?: SupportedUpiApps.OTHER_UPI_ID,
      appName = knownApp?.displayName ?: "UPI / Bank",
    )
  }

  private fun extractPayerName(title: String, body: String, appName: String?): String {
    val candidates = listOf(title, body)
    for (source in candidates) {
      paidYouPattern.find(source)?.groupValues?.get(1)?.let { raw ->
        val cleaned = cleanName(raw)
        if (cleaned.isValidName(appName)) return cleaned
      }
      receivedFromPattern.find(source)?.groupValues?.get(1)?.let { raw ->
        val cleaned = cleanName(raw)
        if (cleaned.isValidName(appName)) return cleaned
      }
      receivedFromSimplePattern.find(source)?.groupValues?.get(1)?.let { raw ->
        val cleaned = cleanName(raw)
        if (cleaned.isValidName(appName)) return cleaned
      }
    }

    // If title is just a person's name (e.g. Title: "Rahul Sharma", Body: "Paid you ₹250")
    val cleanedTitle = cleanName(title)
    if (
      cleanedTitle.isValidName(appName) &&
      !cleanedTitle.contains("₹") &&
      !cleanedTitle.contains("rs", ignoreCase = true) &&
      !cleanedTitle.contains("received", ignoreCase = true) &&
      !cleanedTitle.contains("payment", ignoreCase = true) &&
      !cleanedTitle.contains("credited", ignoreCase = true)
    ) {
      return cleanedTitle
    }

    return "UPI Customer"
  }

  private fun cleanName(raw: String): String =
    raw.trim()
      .trimEnd('.', ',', ':', '-', '•')
      .replace(Regex("""\s+"""), " ")
      .take(36)

  private fun String.isValidName(appName: String?): Boolean {
    if (length < 2) return false
    if (appName != null && equals(appName, ignoreCase = true)) return false
    val lower = lowercase(Locale.ROOT)
    val badPrefixes = listOf("you ", "your ", "money ", "payment", "inr", "upi ", "bank ")
    if (badPrefixes.any { lower.startsWith(it) }) return false
    return any { it.isLetter() }
  }
}
