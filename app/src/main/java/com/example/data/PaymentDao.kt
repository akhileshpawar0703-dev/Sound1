package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PaymentDao {
  @Query("SELECT * FROM payments ORDER BY timestampMillis DESC LIMIT 200")
  fun observeRecentPayments(): Flow<List<PaymentEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertPayment(payment: PaymentEntity): Long

  @Query("DELETE FROM payments WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM payments")
  suspend fun clearAll()
}
