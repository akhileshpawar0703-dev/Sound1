package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [PaymentEntity::class], version = 1, exportSchema = false)
abstract class PayChimeDatabase : RoomDatabase() {
  abstract fun paymentDao(): PaymentDao

  companion object {
    @Volatile
    private var INSTANCE: PayChimeDatabase? = null

    fun getInstance(context: Context): PayChimeDatabase =
      INSTANCE ?: synchronized(this) {
        INSTANCE ?: Room.databaseBuilder(
          context.applicationContext,
          PayChimeDatabase::class.java,
          "paychime_db",
        ).build().also { INSTANCE = it }
      }
  }
}
