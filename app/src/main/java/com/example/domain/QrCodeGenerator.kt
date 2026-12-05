package com.example.domain

import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel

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
}
