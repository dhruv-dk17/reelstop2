package com.example.ui.viewmodel

import android.app.Application
import androidx.compose.ui.graphics.Color
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.GoalConfig
import com.example.repository.GoalRepository
import com.example.ui.theme.FocusGreen
import com.example.ui.theme.WarningOrange
import com.example.ui.theme.WarningRed
import com.example.ui.theme.WarningYellow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class GoalViewModel(application: Application) : AndroidViewModel(application) {

    private val goalRepository = GoalRepository(application)

    val goalConfig: StateFlow<GoalConfig?> = goalRepository.goalConfig
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = GoalConfig()
        )

    fun updateGoalConfig(
        maxReels: Int,
        maxShorts: Int,
        maxMinutes: Int,
        maxSessions: Int,
        notificationsEnabled: Boolean,
        breakReminderMinutes: Int
    ) {
        viewModelScope.launch {
            val updated = GoalConfig(
                id = 1,
                maxReelsPerDay = maxReels,
                maxShortsPerDay = maxShorts,
                maxMinutesPerDay = maxMinutes,
                maxSessionsPerDay = maxSessions,
                isNotificationsEnabled = notificationsEnabled,
                breakReminderMinutes = breakReminderMinutes
            )
            goalRepository.saveGoalConfig(updated)
        }
    }

    fun getStatusColor(usedPercent: Int): Color {
        return when {
            usedPercent < 50 -> FocusGreen
            usedPercent < 75 -> WarningYellow
            usedPercent < 90 -> WarningOrange
            else -> WarningRed
        }
    }
}
