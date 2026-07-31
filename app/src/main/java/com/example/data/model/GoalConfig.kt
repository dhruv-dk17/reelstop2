package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "goal_configs")
data class GoalConfig(
    @PrimaryKey val id: Int = 1,
    val maxReelsPerDay: Int = 50,
    val maxShortsPerDay: Int = 50,
    val maxMinutesPerDay: Int = 45,
    val maxSessionsPerDay: Int = 10,
    val isNotificationsEnabled: Boolean = true,
    val breakReminderMinutes: Int = 15,
    val warningPercentThreshold: Int = 80
)
