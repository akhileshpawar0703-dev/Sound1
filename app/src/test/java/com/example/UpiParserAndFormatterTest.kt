package com.example

import com.example.domain.CurrencyFormatter
import com.example.domain.SpeechPhraseFormatter
import com.example.domain.UpiNotificationParser
import com.example.model.SoundboxLanguage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class UpiParserAndFormatterTest {

  @Test
  fun `parses Google Pay incoming payment`() {
    val parsed =
      UpiNotificationParser.parse(
        packageName = "com.google.android.apps.nbu.paisa.user",
        title = "Rahul Sharma paid you ₹250",
        text = "Money deposited into your bank account",
      )
    assertNotNull(parsed)
    assertEquals(250.0, parsed!!.amount, 0.001)
    assertEquals("Rahul Sharma", parsed.payerName)
    assertEquals("gpay", parsed.appId)
  }

  @Test
  fun `parses PhonePe incoming payment with commas and paise`() {
    val parsed =
      UpiNotificationParser.parse(
        packageName = "com.phonepe.app",
        title = "Money Received",
        text = "Received ₹1,250.50 from Priya Patel via PhonePe",
      )
    assertNotNull(parsed)
    assertEquals(1250.50, parsed!!.amount, 0.001)
    assertEquals("Priya Patel", parsed.payerName)
    assertEquals("phonepe", parsed.appId)
  }

  @Test
  fun `parses Paytm business payment`() {
    val parsed =
      UpiNotificationParser.parse(
        packageName = "com.paytm.business",
        title = "Payment Received",
        text = "Rs. 499.00 received from Amit Verma (amit82@paytm)",
      )
    assertNotNull(parsed)
    assertEquals(499.0, parsed!!.amount, 0.001)
    assertEquals("Amit Verma", parsed.payerName)
    assertEquals("amit82@paytm", parsed.upiHandle)
    assertEquals("paytm", parsed.appId)
  }

  @Test
  fun `parses generic bank UPI credit when allowOtherApps is true`() {
    val parsed =
      UpiNotificationParser.parse(
        packageName = "com.sbi.lotusintouch",
        title = "UPI Credit Alert",
        text = "Your A/C XX1234 is credited with INR 3,500.00 from Sneha Iyer via UPI",
        allowOtherApps = true,
      )
    assertNotNull(parsed)
    assertEquals(3500.0, parsed!!.amount, 0.001)
    assertEquals("other_upi", parsed.appId)
  }

  @Test
  fun `rejects outgoing debit and failed notifications`() {
    val debit =
      UpiNotificationParser.parse(
        packageName = "com.phonepe.app",
        title = "Paid ₹500",
        text = "You paid ₹500 to Grocery Store",
      )
    assertNull(debit)

    val failed =
      UpiNotificationParser.parse(
        packageName = "com.google.android.apps.nbu.paisa.user",
        title = "Payment failed",
        text = "Rahul Sharma paid you ₹250 failed due to bank server",
      )
    assertNull(failed)

    val otp =
      UpiNotificationParser.parse(
        packageName = "net.one97.paytm",
        title = "OTP 482910",
        text = "Use OTP to receive ₹500 cashback offer",
      )
    assertNull(otp)
  }

  @Test
  fun `formats Indian currency and speech words accurately`() {
    assertEquals("₹1,25,000", CurrencyFormatter.formatInr(125000.0))
    assertEquals("₹499.50", CurrencyFormatter.formatInr(499.5))
    assertEquals("₹10", CurrencyFormatter.formatInr(10.0))

    assertEquals(
      "Payment received. two thousand five hundred rupees.",
      SpeechPhraseFormatter.formatAnnouncement(2500.0, SoundboxLanguage.EN),
    )
    assertEquals(
      "Payment received. one hundred twenty five rupees and fifty paise.",
      SpeechPhraseFormatter.formatAnnouncement(125.50, SoundboxLanguage.EN),
    )
    assertEquals(
      "250 रुपये प्राप्त हुए",
      SpeechPhraseFormatter.formatAnnouncement(250.0, SoundboxLanguage.HI),
    )
  }
}
