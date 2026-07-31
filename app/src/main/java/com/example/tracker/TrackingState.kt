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
    val focusScoreToday: Int = 88,
    val streakDays: Int = 7,
    val isStrictLockActive: Boolean = false,
    val strictLockEndTimeMs: Long = 0L
)
