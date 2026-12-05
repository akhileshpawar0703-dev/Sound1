package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payments")
data class PaymentEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val amount: Double,
  val payerName: String,
  val upiHandle: String,
  val appId: String,
  val appName: String,
  val isSimulated: Boolean = false,
  val timestampMillis: Long = System.currentTimeMillis(),
)
