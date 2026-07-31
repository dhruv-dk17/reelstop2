package com.example.repository

import android.content.Context
import com.example.data.local.ReelStopDatabase
import com.example.data.model.DailyUsage
import com.example.data.model.UsageSession
import com.example.tracker.TrackingManager
import com.example.tracker.TrackingState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow

class TrackingRepository(context: Context) {
    private val database = ReelStopDatabase.getDatabase(context)
    private val trackingManager = TrackingManager.getInstance(context)

    val trackingState: StateFlow<TrackingState> = trackingManager.trackingState

    val allSessions: Flow<List<UsageSession>> = database.usageDao().getAllSessions()
    val allDailyUsage: Flow<List<DailyUsage>> = database.usageDao().getAllDailyUsage()

    fun getSessionsForDate(dateString: String): Flow<List<UsageSession>> {
        return database.usageDao().getSessionsForDate(dateString)
    }

    fun getDailyUsageRange(startDate: String, endDate: String): Flow<List<DailyUsage>> {
        return database.usageDao().getDailyUsageRange(startDate, endDate)
    }

    fun simulateScroll(platform: com.example.data.model.ShortFormPlatform) {
        trackingManager.registerScrollEvent(platform)
    }

    fun startSession(platform: com.example.data.model.ShortFormPlatform) {
        trackingManager.startSession(platform)
    }

    fun endSession() {
        trackingManager.endSession()
    }

    fun pauseTracking() {
        trackingManager.pauseTracking()
    }

    fun resumeTracking() {
        trackingManager.resumeTracking()
    }

    fun toggleOverlayVisibility(visible: Boolean) {
        trackingManager.toggleOverlayVisibility(visible)
    }

    fun enableStrictLock(hours: Int) {
        trackingManager.enableStrictLock(hours)
    }

    fun disableStrictLock() {
        trackingManager.disableStrictLock()
    }

    fun setFriendLock(isLocked: Boolean, pin: String = "1234", friendName: String = "Alex") {
        trackingManager.setFriendLock(isLocked, pin, friendName)
    }

    fun unlockWithFriendPin(enteredPin: String): Boolean {
        return trackingManager.unlockWithFriendPin(enteredPin)
    }

    fun setMaxReelsGoal(goal: Int) {
        trackingManager.setMaxReelsGoal(goal)
    }

    suspend fun refreshData() {
        trackingManager.refreshData()
    }

    suspend fun clearAllData() {
        trackingManager.clearAllData()
    }
}
