package com.example

import com.example.domain.CurrencyFormatter
import com.example.domain.QrCodeGenerator
import com.example.domain.SpeechPhraseFormatter
import com.example.domain.UpiNotificationParser
import com.example.model.SoundboxLanguage
import com.example.service.SystemStatusHelper
import com.example.service.UpiTxnStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpiParserAndFormatterTest {

  @Test
  fun `generates scannable UPI QR matrix`() {
    val uriText = "upi://pay?pa=mystore@okaxis&pn=My%20Store&tn=Payment&tr=PC1001&cu=INR&am=250.00"
    val matrix = QrCodeGenerator.encode(uriText)
    assertNotNull(matrix)
    assertTrue(matrix!!.size >= 21)
  }

  @Test
  fun `parses NPCI UPI intent responses accurately`() {
    val success =
      SystemStatusHelper.parseUpiResponse(
        "txnId=UPI998877&responseCode=00&Status=SUCCESS&txnRef=PC1001&ApprovalRefNo=456789",
      )
    assertEquals(UpiTxnStatus.SUCCESS, success.status)
    assertEquals("UPI998877", success.txnId)
    assertEquals("456789", success.approvalRefNo)

    val failed =
      SystemStatusHelper.parseUpiResponse("Status=FAILURE&responseCode=ZM")
    assertEquals(UpiTxnStatus.FAILURE, failed.status)

    val cancelled = SystemStatusHelper.parseUpiResponse(null)
    assertEquals(UpiTxnStatus.CANCELLED, cancelled.status)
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

  @Test
  fun `parses incoming UPI and bank credit notifications and ignores debits or promos`() {
    val gpay =
      UpiNotificationParser.parse(
        packageName = "com.google.android.apps.nbu.paisa.user",
        title = "Rahul Sharma",
        body = "Rahul Sharma paid you ₹250.00",
      )
    assertNotNull(gpay)
    assertEquals(250.0, gpay!!.amount, 0.01)
    assertEquals("Rahul Sharma", gpay.payerName)
    assertEquals("gpay", gpay.appId)

    val phonepe =
      UpiNotificationParser.parse(
        packageName = "com.phonepe.app",
        title = "Money Received",
        body = "Received Rs. 1,250.50 from Priya Patel via UPI",
      )
    assertNotNull(phonepe)
    assertEquals(1250.50, phonepe!!.amount, 0.01)
    assertEquals("Priya Patel", phonepe.payerName)
    assertEquals("phonepe", phonepe.appId)

    val paytm =
      UpiNotificationParser.parse(
        packageName = "net.one97.paytm",
        title = "Payment Received",
        body = "You have received ₹150 from Amit Verma",
      )
    assertNotNull(paytm)
    assertEquals(150.0, paytm!!.amount, 0.01)
    assertEquals("Amit Verma", paytm.payerName)
    assertEquals("paytm", paytm.appId)

    val bankSms =
      UpiNotificationParser.parse(
        packageName = "com.google.android.apps.messaging",
        title = "HDFC Bank",
        body = "A/c XX1234 credited for Rs 499.00 on 05-12-26 by UPI Ref 987654",
      )
    assertNotNull(bankSms)
    assertEquals(499.0, bankSms!!.amount, 0.01)
    assertEquals("bank_sms", bankSms.appId)

    // Respect allowBankSms = false
    assertNull(
      UpiNotificationParser.parse(
        packageName = "com.google.android.apps.messaging",
        title = "HDFC Bank",
        body = "A/c XX1234 credited for Rs 499.00 by UPI",
        allowBankSms = false,
      ),
    )

    // Reject debits, collect requests, and cashback promos
    assertNull(
      UpiNotificationParser.parse(
        packageName = "com.google.android.apps.nbu.paisa.user",
        title = "Paid to Amit",
        body = "You paid ₹500 to Amit Verma",
      ),
    )
    assertNull(
      UpiNotificationParser.parse(
        packageName = "com.phonepe.app",
        title = "Payment Request",
        body = "Amit Verma has requested ₹300 from you",
      ),
    )
    assertNull(
      UpiNotificationParser.parse(
        packageName = "net.one97.paytm",
        title = "Paytm Offer",
        body = "Win up to ₹100 cashback received on next scan!",
      ),
    )
  }
}
