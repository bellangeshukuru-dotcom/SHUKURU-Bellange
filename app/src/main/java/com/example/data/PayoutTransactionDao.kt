package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface PayoutTransactionDao {
    @Insert
    suspend fun insert(transaction: PayoutTransaction)

    @Query("SELECT * FROM payout_transactions ORDER BY timestamp DESC")
    fun getAllTransactions(): Flow<List<PayoutTransaction>>

    @Query("DELETE FROM payout_transactions")
    suspend fun clearAll()
}
