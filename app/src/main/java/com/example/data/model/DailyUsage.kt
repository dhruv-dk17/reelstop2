package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "daily_usage")
data class DailyUsage(
    @PrimaryKey val dateString: String, // YYYY-MM-DD
    val totalReels: Int = 0,
    val totalShorts: Int = 0,
    val totalScrolls: Int = 0,
    val totalDurationSeconds: Long = 0,
    val sessionsCount: Int = 0,
    val longestSessionSeconds: Long = 0,
    val focusScore: Int = 100, // 0 to 100
    val lastUpdatedTimestamp: Long = System.currentTimeMillis()
)
