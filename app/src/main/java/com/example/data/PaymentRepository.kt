package com.example.data

import kotlinx.coroutines.flow.Flow

class PaymentRepository(private val paymentDao: PaymentDao) {
  val payments: Flow<List<PaymentEntity>> = paymentDao.observeRecentPayments()

  suspend fun recordPayment(payment: PaymentEntity): Long = paymentDao.insertPayment(payment)

  suspend fun deletePayment(id: Long) = paymentDao.deleteById(id)

  suspend fun clearAllPayments() = paymentDao.clearAll()
}
