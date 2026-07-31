package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.DailyUsage
import com.example.data.model.ShortFormPlatform
import com.example.data.model.UsageSession
import com.example.repository.TrackingRepository
import com.example.tracker.TrackingState
import com.example.service.AiQuotaState
import com.example.service.GeminiAiService
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class DashboardViewModel(application: Application) : AndroidViewModel(application) {

    private val trackingRepository = TrackingRepository(application)
    private val geminiAiService = GeminiAiService.getInstance(application)

    val trackingState: StateFlow<TrackingState> = trackingRepository.trackingState
    val aiQuotaState: StateFlow<AiQuotaState> = geminiAiService.quotaState

    val allSessions: StateFlow<List<UsageSession>> = trackingRepository.allSessions
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val allDailyUsage: StateFlow<List<DailyUsage>> = trackingRepository.allDailyUsage
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    fun fetchAiCoachAdvice() {
        val state = trackingState.value
        val totalReels = state.reelsWatchedToday + state.shortsWatchedToday
        val totalMins = (state.totalTimeTodaySeconds / 60).toInt()
        viewModelScope.launch {
            geminiAiService.generateAiHabitAdvice(
                reelsScrolled = totalReels,
                minutesWatched = totalMins,
                lockoutsCount = if (state.isStrictLockActive) 1 else 0
            )
        }
    }

    fun simulateScroll(platform: ShortFormPlatform) {
        trackingRepository.simulateScroll(platform)
    }

    fun startSession(platform: ShortFormPlatform) {
        trackingRepository.startSession(platform)
    }

    fun endSession() {
        trackingRepository.endSession()
    }

    fun pauseTracking() {
        trackingRepository.pauseTracking()
    }

    fun resumeTracking() {
        trackingRepository.resumeTracking()
    }

    fun toggleOverlayVisibility(visible: Boolean) {
        trackingRepository.toggleOverlayVisibility(visible)
    }

    fun enableStrictLock(hours: Int) {
        trackingRepository.enableStrictLock(hours)
    }

    fun disableStrictLock() {
        trackingRepository.disableStrictLock()
    }

    fun setFriendLock(isLocked: Boolean, pin: String = "1234", friendName: String = "Alex") {
        trackingRepository.setFriendLock(isLocked, pin, friendName)
    }

    fun unlockWithFriendPin(enteredPin: String): Boolean {
        return trackingRepository.unlockWithFriendPin(enteredPin)
    }

    fun setMaxReelsGoal(goal: Int) {
        trackingRepository.setMaxReelsGoal(goal)
    }

    fun refreshData() {
        viewModelScope.launch {
            trackingRepository.refreshData()
        }
    }
}
