package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "payout_transactions")
data class PayoutTransaction(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val type: String,          // "Chimoney", "Momo", "Airtime"
    val recipient: String,     // email or phone number
    val amountUSD: Double,
    val status: String,        // "SUCCESS", "FAILED", "PENDING"
    val timestamp: Long = System.currentTimeMillis(),
    val errorDetails: String? = null
)
