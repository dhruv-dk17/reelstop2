package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey

enum class RelationshipType {
    FRIENDS,
    STUDY_PARTNER,
    ACCOUNTABILITY_PARTNER,
    FAMILY_PEER
}

@Entity(tableName = "accountability_partners")
data class AccountabilityPartner(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val isEnabled: Boolean = true,
    val uniquePairingCode: String = "",
    val partnerPairingCode: String = "",
    val partnerName: String = "Friend B",
    val relationshipType: RelationshipType = RelationshipType.FRIENDS,
    val isPermissionGranted: Boolean = false, // Permission consent step: user must explicitly grant permission
    val permissionGrantTimestamp: Long = 0L,
    val allowedStartHour: Int = 19, // 7 PM
    val allowedEndHour: Int = 20,   // 8 PM
    val isLockOutsideWindow: Boolean = false,
    val isLockOnLimitReached: Boolean = true,
    val partnerDailyReelsLimit: Int = 40,
    val partnerDailyShortsLimit: Int = 40,
    val partnerDailyMinutesLimit: Int = 45,
    val partnerTodayMinutesUsed: Int = 18,
    val partnerTodayReelsWatched: Int = 22,
    val partnerTodayShortsWatched: Int = 14,
    val partnerFocusScore: Int = 85,
    val lastSyncTime: Long = System.currentTimeMillis()
)

