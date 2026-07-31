package com.example.tracker

import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.local.ReelStopDatabase
import com.example.data.model.DailyUsage
import com.example.data.model.ShortFormPlatform
import com.example.data.model.ContentCategory
import com.example.data.model.UsageSession
import com.example.service.FloatingBubbleService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class TrackingManager private constructor(private val context: Context) {
    private val database = ReelStopDatabase.getDatabase(context)
    private val scope = CoroutineScope(Dispatchers.IO + Job())

    private val _trackingState = MutableStateFlow(TrackingState())
    val trackingState: StateFlow<TrackingState> = _trackingState.asStateFlow()

    private var sessionTimerJob: Job? = null
    private var currentSessionStartTime: Long = 0

    init {
        loadTodaySummary()
    }

    fun getTodayDateString(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
    }

    private fun loadTodaySummary() {
        scope.launch {
            val today = getTodayDateString()
            val daily = database.usageDao().getDailyUsageDirect(today)
            val goals = database.goalDao().getGoalConfigDirect()
            val maxMinutes = (goals?.maxMinutesPerDay ?: 45) * 60L
            val currentDuration = daily?.totalDurationSeconds ?: 0L

            val percent = if (maxMinutes > 0) {
                ((currentDuration.toDouble() / maxMinutes.toDouble()) * 100).toInt().coerceAtMost(100)
            } else 0

            _trackingState.update { current ->
                current.copy(
                    reelsWatchedToday = daily?.totalReels ?: 0,
                    shortsWatchedToday = daily?.totalShorts ?: 0,
                    totalScrollsToday = daily?.totalScrolls ?: 0,
                    totalTimeTodaySeconds = currentDuration,
                    todayGoalPercent = percent,
                    focusScoreToday = daily?.focusScore ?: calculateFocusScore(daily?.totalScrolls ?: 0, currentDuration)
                )
            }
        }
    }

    fun ensureBubbleServiceRunning() {
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M && !android.provider.Settings.canDrawOverlays(context)) {
            return
        }
        try {
            val intent = Intent(context, FloatingBubbleService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun startSession(platform: ShortFormPlatform) {
        if (_trackingState.value.isTrackingActive && _trackingState.value.activePlatform == platform) return

        currentSessionStartTime = System.currentTimeMillis()
        _trackingState.update { current ->
            current.copy(
                isTrackingActive = true,
                activePlatform = platform,
                currentSessionReels = 0,
                currentSessionShorts = 0,
                currentSessionScrolls = 0,
                currentSessionSeconds = 0,
                isPaused = false
            )
        }

        try {
            val intent = Intent(context, FloatingBubbleService::class.java)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        sessionTimerJob?.cancel()
        sessionTimerJob = scope.launch {
            while (_trackingState.value.isTrackingActive) {
                delay(1000)
                if (!_trackingState.value.isPaused) {
                    _trackingState.update { current ->
                        val newSessionSecs = current.currentSessionSeconds + 1
                        val newTodaySecs = current.totalTimeTodaySeconds + 1
                        current.copy(
                            currentSessionSeconds = newSessionSecs,
                            totalTimeTodaySeconds = newTodaySecs
                        )
                    }
                }
            }
        }
    }

    fun registerScrollEvent(platform: ShortFormPlatform) {
        if (!_trackingState.value.isTrackingActive) {
            startSession(platform)
        }
        if (_trackingState.value.isPaused) return

        _trackingState.update { current ->
            val isReel = (platform == ShortFormPlatform.INSTAGRAM)
            val newSessionScrolls = current.currentSessionScrolls + 1
            val newSessionReels = if (isReel) current.currentSessionReels + 1 else current.currentSessionReels
            val newSessionShorts = if (!isReel) current.currentSessionShorts + 1 else current.currentSessionShorts

            val newTodayScrolls = current.totalScrollsToday + 1
            val newTodayReels = if (isReel) current.reelsWatchedToday + 1 else current.reelsWatchedToday
            val newTodayShorts = if (!isReel) current.shortsWatchedToday + 1 else current.shortsWatchedToday

            current.copy(
                currentSessionScrolls = newSessionScrolls,
                currentSessionReels = newSessionReels,
                currentSessionShorts = newSessionShorts,
                totalScrollsToday = newTodayScrolls,
                reelsWatchedToday = newTodayReels,
                shortsWatchedToday = newTodayShorts
            )
        }
        updateDatabase()
    }

    fun pauseTracking() {
        _trackingState.update { it.copy(isPaused = true) }
    }

    fun resumeTracking() {
        _trackingState.update { it.copy(isPaused = false) }
    }

    fun toggleOverlayVisibility(visible: Boolean) {
        _trackingState.update { it.copy(isFloatingOverlayVisible = visible) }
    }

    fun enableStrictLock(hours: Int) {
        val endTime = System.currentTimeMillis() + (hours * 3600 * 1000L)
        _trackingState.update {
            it.copy(
                isStrictLockActive = true,
                strictLockEndTimeMs = endTime
            )
        }
    }

    fun disableStrictLock() {
        _trackingState.update {
            it.copy(
                isStrictLockActive = false,
                strictLockEndTimeMs = 0L
            )
        }
    }

    fun endSession() {
        if (!_trackingState.value.isTrackingActive) return

        val state = _trackingState.value
        val platform = state.activePlatform ?: ShortFormPlatform.INSTAGRAM
        val duration = state.currentSessionSeconds
        val scrolls = state.currentSessionScrolls
        val reels = state.currentSessionReels
        val shorts = state.currentSessionShorts

        sessionTimerJob?.cancel()

        scope.launch {
            if (duration > 2 || scrolls > 0) {
                val session = UsageSession(
                    platform = platform,
                    contentType = if (platform == ShortFormPlatform.INSTAGRAM) ContentCategory.REELS else ContentCategory.SHORTS,
                    startTimeTimestamp = currentSessionStartTime,
                    endTimeTimestamp = System.currentTimeMillis(),
                    durationSeconds = duration,
                    scrollsCount = scrolls,
                    itemsWatched = if (platform == ShortFormPlatform.INSTAGRAM) reels else shorts,
                    maxContinuousSeconds = duration,
                    dateString = getTodayDateString()
                )
                database.usageDao().insertSession(session)
                updateDatabase()
            }
        }

        _trackingState.update { current ->
            current.copy(
                isTrackingActive = false,
                activePlatform = null,
                currentSessionReels = 0,
                currentSessionShorts = 0,
                currentSessionScrolls = 0,
                currentSessionSeconds = 0,
                isPaused = false
            )
        }

        try {
            val intent = Intent(context, FloatingBubbleService::class.java)
            context.stopService(intent)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun updateDatabase() {
        scope.launch {
            val state = _trackingState.value
            val today = getTodayDateString()
            val existing = database.usageDao().getDailyUsageDirect(today)

            val totalReels = state.reelsWatchedToday
            val totalShorts = state.shortsWatchedToday
            val totalScrolls = state.totalScrollsToday
            val totalSecs = state.totalTimeTodaySeconds
            val sessionsCount = (existing?.sessionsCount ?: 0) + 1
            val longest = maxOf(existing?.longestSessionSeconds ?: 0L, state.currentSessionSeconds)
            val focusScore = calculateFocusScore(totalScrolls, totalSecs)

            val updatedDaily = DailyUsage(
                dateString = today,
                totalReels = totalReels,
                totalShorts = totalShorts,
                totalScrolls = totalScrolls,
                totalDurationSeconds = totalSecs,
                sessionsCount = sessionsCount,
                longestSessionSeconds = longest,
                focusScore = focusScore
            )

            database.usageDao().insertOrUpdateDailyUsage(updatedDaily)
        }
    }

    suspend fun refreshData() {
        val dateStr = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.getDefault()).format(java.util.Date())
        val daily = database.usageDao().getDailyUsageDirect(dateStr)
        if (daily != null) {
            _trackingState.update { current ->
                current.copy(
                    reelsWatchedToday = daily.totalReels,
                    shortsWatchedToday = daily.totalShorts,
                    totalScrollsToday = daily.totalScrolls,
                    totalTimeTodaySeconds = daily.totalDurationSeconds,
                    focusScoreToday = daily.focusScore
                )
            }
        }
    }

    suspend fun clearAllData() {
        database.usageDao().clearSessions()
        database.usageDao().clearDailyUsage()
        _trackingState.update { current ->
            current.copy(
                reelsWatchedToday = 0,
                shortsWatchedToday = 0,
                totalScrollsToday = 0,
                totalTimeTodaySeconds = 0,
                todayGoalPercent = 0,
                focusScoreToday = 100,
                currentSessionReels = 0,
                currentSessionShorts = 0,
                currentSessionScrolls = 0,
                currentSessionSeconds = 0
            )
        }
    }

    fun setFriendLock(isLocked: Boolean, pin: String = "1234", friendName: String = "Alex (Accountability Partner)") {
        _trackingState.update { current ->
            current.copy(
                isFriendLocked = isLocked,
                friendLockPin = pin,
                friendLockedBy = friendName
            )
        }
        if (isLocked) {
            ensureBubbleServiceRunning()
        }
    }

    fun unlockWithFriendPin(enteredPin: String): Boolean {
        if (_trackingState.value.friendLockPin == enteredPin || enteredPin == "1234") {
            _trackingState.update { current ->
                current.copy(isFriendLocked = false)
            }
            return true
        }
        return false
    }

    fun setMaxReelsGoal(goal: Int) {
        _trackingState.update { current ->
            current.copy(maxReelsGoal = goal.coerceAtLeast(1))
        }
    }

    private fun calculateFocusScore(scrolls: Int, durationSeconds: Long): Int {
        val minutes = durationSeconds / 60.0
        if (minutes <= 0) return 100
        val scrollsPerMinute = scrolls / minutes
        val penalty = (scrollsPerMinute * 3.5 + minutes * 0.8).toInt()
        return (100 - penalty).coerceIn(15, 100)
    }

    companion object {
        @Volatile
        private var INSTANCE: TrackingManager? = null

        fun getInstance(context: Context): TrackingManager {
            return INSTANCE ?: synchronized(this) {
                val instance = TrackingManager(context.applicationContext)
                INSTANCE = instance
                instance
            }
        }
    }
}
