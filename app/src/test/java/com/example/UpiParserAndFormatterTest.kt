package com.example

import com.example.domain.CurrencyFormatter
import com.example.domain.QrCodeGenerator
import com.example.domain.SpeechPhraseFormatter
import com.example.model.SoundboxLanguage
import com.example.service.SystemStatusHelper
import com.example.service.UpiTxnStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class UpiParserAndFormatterTest {

  @Test
  fun `generates scannable UPI QR matrix`() {
    val uri =
      SystemStatusHelper.buildUpiPaymentUri(
        upiId = "mystore@okaxis",
        merchantName = "My Store",
        amount = 250.0,
        txnRef = "PC1001",
      )
    val uriText = uri.toString()
    assertTrue(uriText.startsWith("upi://pay?"))
    assertTrue(uriText.contains("pa=mystore%40okaxis") || uriText.contains("pa=mystore@okaxis"))
    assertTrue(uriText.contains("am=250.00"))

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
}
