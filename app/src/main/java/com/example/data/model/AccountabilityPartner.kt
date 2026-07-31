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
    val isPermissionGrantedByMe: Boolean = false, // Explicit grant from device owner to peer
    val isConfirmedByPeer: Boolean = false, // Explicit authentication confirmation from peer (User B)
    val permissionGrantTimestamp: Long = 0L,
    val allowedStartHour: Int = 19, // 7 PM
    val allowedEndHour: Int = 20,   // 8 PM
    val isLockOutsideWindow: Boolean = false,
    val isLockOnLimitReached: Boolean = true,
    val allowedSessionMinutes: Int = 15,
    val sessionTimerStartMs: Long = 0L,
    val isSessionActive: Boolean = false,
    val isSessionLockedByPeer: Boolean = false,
    val masterPinCode: String = "1234",
    val partnerDailyReelsLimit: Int = 40,
    val partnerDailyShortsLimit: Int = 40,
    val partnerDailyMinutesLimit: Int = 45,
    val partnerTodayMinutesUsed: Int = 0,
    val partnerTodayReelsWatched: Int = 0,
    val partnerTodayShortsWatched: Int = 0,
    val partnerFocusScore: Int = 100,
    val lastSyncTime: Long = System.currentTimeMillis()
)


