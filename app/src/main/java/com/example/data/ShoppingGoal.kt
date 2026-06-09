package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "shopping_goals")
data class ShoppingGoal(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val name: String,
    val costUSD: Double,
    val isPurchased: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)
