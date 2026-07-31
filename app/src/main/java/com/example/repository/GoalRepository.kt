package com.example.repository

import android.content.Context
import com.example.data.local.ReelStopDatabase
import com.example.data.model.GoalConfig
import com.example.service.NotificationHelper
import kotlinx.coroutines.flow.Flow

class GoalRepository(context: Context) {
    private val database = ReelStopDatabase.getDatabase(context)
    private val notificationHelper = NotificationHelper(context)

    val goalConfig: Flow<GoalConfig?> = database.goalDao().getGoalConfig()

    suspend fun saveGoalConfig(config: GoalConfig) {
        database.goalDao().insertOrUpdateGoalConfig(config)
    }

    fun checkAndSendGoalNotifications(reelsToday: Int, shortsToday: Int, minutesToday: Int, config: GoalConfig) {
        if (!config.isNotificationsEnabled) return

        // Warning threshold (80%)
        val reelWarn = (config.maxReelsPerDay * config.warningPercentThreshold) / 100
        val shortWarn = (config.maxShortsPerDay * config.warningPercentThreshold) / 100

        if (reelsToday == reelWarn && reelsToday > 0) {
            notificationHelper.sendGoalWarningNotification(reelsToday, config.maxReelsPerDay, "Instagram Reels")
        } else if (reelsToday >= config.maxReelsPerDay && reelsToday > 0) {
            notificationHelper.sendGoalReachedNotification("Instagram Reels")
        }

        if (shortsToday == shortWarn && shortsToday > 0) {
            notificationHelper.sendGoalWarningNotification(shortsToday, config.maxShortsPerDay, "YouTube Shorts")
        } else if (shortsToday >= config.maxShortsPerDay && shortsToday > 0) {
            notificationHelper.sendGoalReachedNotification("YouTube Shorts")
        }
    }

    fun sendBreakReminder() {
        notificationHelper.sendBreakReminderNotification()
    }
}
