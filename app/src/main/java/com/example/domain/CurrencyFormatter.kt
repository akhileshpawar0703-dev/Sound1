package com.example.domain

import com.example.model.SoundboxLanguage
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.floor
import kotlin.math.roundToInt
import kotlin.math.roundToLong

object CurrencyFormatter {

  fun formatInr(amount: Double): String {
    val roundedCents = (amount * 100.0).roundToLong()
    val rupees = roundedCents / 100
    val paise = (roundedCents % 100).toInt()
    val grouped = formatIndianInteger(rupees)
    return if (paise == 0) {
      "₹$grouped"
    } else {
      "₹$grouped.${paise.toString().padStart(2, '0')}"
    }
  }

  private fun formatIndianInteger(value: Long): String {
    val raw = value.toString()
    if (raw.length <= 3) return raw
    val lastThree = raw.takeLast(3)
    val rest = raw.dropLast(3)
    val groupedRest = rest.reversed().chunked(2).joinToString(",").reversed()
    return "$groupedRest,$lastThree"
  }

  fun formatTime(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("h:mm a", Locale.ENGLISH)
    return formatter.format(Date(timestampMillis))
  }

  fun formatFullDateTime(timestampMillis: Long): String {
    val formatter = SimpleDateFormat("dd MMM yyyy, h:mm a", Locale.ENGLISH)
    return formatter.format(Date(timestampMillis))
  }

  fun isToday(timestampMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean {
    val c1 = Calendar.getInstance().apply { timeInMillis = timestampMillis }
    val c2 = Calendar.getInstance().apply { timeInMillis = nowMillis }
    return c1.get(Calendar.YEAR) == c2.get(Calendar.YEAR) &&
      c1.get(Calendar.DAY_OF_YEAR) == c2.get(Calendar.DAY_OF_YEAR)
  }
}

object SpeechPhraseFormatter {

  private val ones =
    arrayOf(
      "",
      "one",
      "two",
      "three",
      "four",
      "five",
      "six",
      "seven",
      "eight",
      "nine",
      "ten",
      "eleven",
      "twelve",
      "thirteen",
      "fourteen",
      "fifteen",
      "sixteen",
      "seventeen",
      "eighteen",
      "nineteen",
    )

  private val tens =
    arrayOf(
      "",
      "",
      "twenty",
      "thirty",
      "forty",
      "fifty",
      "sixty",
      "seventy",
      "eighty",
      "ninety",
    )

  fun numberToIndianWords(n: Long): String {
    if (n <= 0L) return "zero"
    val parts = mutableListOf<String>()
    var rem = n

    val scales =
      listOf(
        10_000_000L to "crore",
        100_000L to "lakh",
        1_000L to "thousand",
        100L to "hundred",
      )

    for ((divisor, label) in scales) {
      if (rem >= divisor) {
        parts.add("${numberToIndianWords(rem / divisor)} $label")
        rem %= divisor
      }
    }
    if (rem > 0) {
      parts.add(twoDigits(rem.toInt()))
    }
    return parts.joinToString(" ")
  }

  private fun twoDigits(n: Int): String =
    if (n < 20) {
      ones[n]
    } else {
      val ten = tens[n / 10]
      val one = ones[n % 10]
      if (one.isEmpty()) ten else "$ten $one"
    }

  fun formatAnnouncement(amount: Double, language: SoundboxLanguage): String {
    val rounded = (amount * 100.0).roundToLong()
    val rupees = rounded / 100L
    val paise = (rounded % 100L).toInt()

    return if (language == SoundboxLanguage.EN) {
      val rupeeWords = numberToIndianWords(rupees)
      val rupeeUnit = if (rupees == 1L) "rupee" else "rupees"
      if (paise > 0) {
        val paiseWords = numberToIndianWords(paise.toLong())
        "Payment received. $rupeeWords $rupeeUnit and $paiseWords paise."
      } else {
        "Payment received. $rupeeWords $rupeeUnit."
      }
    } else {
      val paisePart = if (paise > 0) " $paise ${language.paiseUnit}" else ""
      "$rupees ${language.rupeeUnit}$paisePart ${language.receivedSuffix}"
    }
  }
}
