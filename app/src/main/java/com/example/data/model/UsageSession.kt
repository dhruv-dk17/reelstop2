package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class ShortFormPlatform {
    INSTAGRAM,
    YOUTUBE
}

enum class ContentCategory {
    REELS,
    SHORTS
}

@Entity(tableName = "usage_sessions")
data class UsageSession(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val platform: ShortFormPlatform,
    val contentType: ContentCategory,
    val startTimeTimestamp: Long,
    val endTimeTimestamp: Long,
    val durationSeconds: Long,
    val scrollsCount: Int,
    val itemsWatched: Int,
    val maxContinuousSeconds: Long,
    val dateString: String // YYYY-MM-DD format
)
