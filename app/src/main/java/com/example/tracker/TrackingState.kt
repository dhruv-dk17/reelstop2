package com.example.tracker

import com.example.data.model.ShortFormPlatform

data class TrackingState(
    val isTrackingActive: Boolean = false,
    val activePlatform: ShortFormPlatform? = null,
    val reelsWatchedToday: Int = 0,
    val shortsWatchedToday: Int = 0,
    val totalScrollsToday: Int = 0,
    val totalTimeTodaySeconds: Long = 0,
    val currentSessionReels: Int = 0,
    val currentSessionShorts: Int = 0,
    val currentSessionScrolls: Int = 0,
    val currentSessionSeconds: Long = 0,
    val todayGoalPercent: Int = 0,
    val isPaused: Boolean = false,
    val isFloatingOverlayVisible: Boolean = false,
    val focusScoreToday: Int = 100,
    val streakDays: Int = 0,
    val isStrictLockActive: Boolean = false,
    val strictLockEndTimeMs: Long = 0L,
    val maxReelsGoal: Int = 15,
    val isFriendLocked: Boolean = false,
    val friendLockPin: String = "1234",
    val friendLockedBy: String = "Alex (Accountability Partner)"
) {
    val isOverGoal: Boolean get() = totalScrollsToday > maxReelsGoal
    val excessScrolls: Int get() = (totalScrollsToday - maxReelsGoal).coerceAtLeast(0)
    
    // Points calculation: Positive bonus if under goal, negative penalty if over goal
    val rankPoints: Int get() {
        return if (totalScrollsToday <= maxReelsGoal) {
            500 + (maxReelsGoal - totalScrollsToday) * 20
        } else {
            - (excessScrolls * 50)
        }
    }
}
