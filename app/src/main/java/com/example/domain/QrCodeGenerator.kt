package com.example.domain

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.net.Uri
import androidx.core.content.FileProvider
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

data class QrMatrix(
  val size: Int,
  val modules: BooleanArray,
) {
  operator fun get(x: Int, y: Int): Boolean = modules[y * size + x]
}

object QrCodeGenerator {

  fun encode(content: String, quietZone: Int = 2): QrMatrix? =
    runCatching {
      val hints =
        mapOf(
          EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
          EncodeHintType.MARGIN to quietZone,
        )
      val bitMatrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, 0, 0, hints)
      val size = bitMatrix.width
      val modules = BooleanArray(size * size)
      for (y in 0 until size) {
        for (x in 0 until size) {
          modules[y * size + x] = bitMatrix.get(x, y)
        }
      }
      QrMatrix(size = size, modules = modules)
    }.getOrNull()

  fun createShareableStandeeUri(
    context: Context,
    storeName: String,
    upiId: String,
    upiContent: String,
    amountFormatted: String?,
  ): Uri? =
    runCatching {
      val matrix = encode(upiContent, quietZone = 2) ?: return null
      val width = 760
      val height = 960
      val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
      val canvas = Canvas(bitmap)
      canvas.drawColor(Color.WHITE)

      // Top emerald banner
      val bannerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B7A5C") }
      canvas.drawRect(0f, 0f, width.toFloat(), 132f, bannerPaint)

      val headerPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.WHITE
          textSize = 32f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
      canvas.drawText("SCAN & PAY WITH ANY UPI APP", width / 2f, 78f, headerPaint)

      val storePaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#10181B")
          textSize = 40f
          typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
      canvas.drawText(storeName.take(28), width / 2f, 200f, storePaint)

      var qrTop = 240f
      if (amountFormatted != null) {
        val amtPaint =
          Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0B7A5C")
            textSize = 36f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
          }
        canvas.drawText("Amount: $amountFormatted", width / 2f, 256f, amtPaint)
        qrTop = 285f
      }

      val qrSizePx = 500f
      val qrLeft = (width - qrSizePx) / 2f
      val cell = qrSizePx / matrix.size
      val modulePaint = Paint().apply { color = Color.parseColor("#10181B") }
      for (y in 0 until matrix.size) {
        for (x in 0 until matrix.size) {
          if (matrix[x, y]) {
            canvas.drawRect(
              qrLeft + x * cell,
              qrTop + y * cell,
              qrLeft + (x + 1) * cell + 0.5f,
              qrTop + (y + 1) * cell + 0.5f,
              modulePaint,
            )
          }
        }
      }

      val upiPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#10181B")
          textSize = 28f
          typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
          textAlign = Paint.Align.CENTER
        }
      canvas.drawText(upiId, width / 2f, qrTop + qrSizePx + 58f, upiPaint)

      val footerPaint =
        Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = Color.parseColor("#546469")
          textSize = 22f
          textAlign = Paint.Align.CENTER
        }
      canvas.drawText("GPay  •  PhonePe  •  Paytm  •  BHIM  •  PayChime", width / 2f, height - 38f, footerPaint)

      val dir = File(context.cacheDir, "qr").apply { mkdirs() }
      val file = File(dir, "paychime_upi_qr.png")
      FileOutputStream(file).use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
      }
      bitmap.recycle()

      FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
    }.getOrNull()
}
