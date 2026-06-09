package com.example.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "focus_sessions")
data class FocusSession(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val jobName: String,
    val hourlyRate: Double,
    val durationSeconds: Long,
    val totalEarned: Double,
    val timestamp: Long = System.currentTimeMillis()
)
