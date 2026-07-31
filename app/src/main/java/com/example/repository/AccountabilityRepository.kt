package com.example.repository

import android.content.Context
import com.example.data.local.ReelStopDatabase
import com.example.data.model.AccountabilityPartner
import com.example.service.NotificationHelper
import com.example.tracker.TrackingManager
import kotlinx.coroutines.flow.Flow

class AccountabilityRepository(private val context: Context) {
    private val database = ReelStopDatabase.getDatabase(context)
    private val notificationHelper = NotificationHelper(context)
    private val trackingManager = TrackingManager.getInstance(context)

    val allPartners: Flow<List<AccountabilityPartner>> =
        database.accountabilityDao().getAllAccountabilityPartners()

    suspend fun saveAccountabilityPartner(partner: AccountabilityPartner) {
        database.accountabilityDao().insertOrUpdateAccountabilityPartner(partner)
    }

    suspend fun pairWithCode(code: String, partnerName: String): Boolean {
        val cleanName = if (partnerName.isNotBlank()) partnerName.trim() else "Friend B"
        val uniqueCode = if (code.isNotBlank()) code.trim().uppercase() else "PAIR-" + java.util.UUID.randomUUID().toString().take(6).uppercase()

        val newPartner = AccountabilityPartner(
            id = 0L,
            isEnabled = true,
            uniquePairingCode = uniqueCode,
            partnerPairingCode = uniqueCode,
            partnerName = cleanName,
            isPermissionGrantedByMe = false, // Awaiting confirmation/authentication
            isConfirmedByPeer = false,       // Peer (User B) must authenticate and confirm
            allowedSessionMinutes = 15,
            sessionTimerStartMs = 0L,
            isSessionActive = false,
            isSessionLockedByPeer = false,
            partnerTodayMinutesUsed = 0,
            partnerTodayReelsWatched = 0,
            partnerTodayShortsWatched = 0,
            partnerFocusScore = 100,
            lastSyncTime = System.currentTimeMillis()
        )

        database.accountabilityDao().insertOrUpdateAccountabilityPartner(newPartner)
        notificationHelper.sendAccountabilityAlert(
            cleanName,
            "Pairing request sent to $cleanName ($uniqueCode). Awaiting User B's PIN authentication & confirmation."
        )
        return true
    }

    suspend fun setPermissionConsent(partnerId: Long, granted: Boolean) {
        val current = database.accountabilityDao().getPartnerById(partnerId) ?: return
        val updated = current.copy(
            isPermissionGrantedByMe = granted,
            isConfirmedByPeer = granted,
            permissionGrantTimestamp = if (granted) System.currentTimeMillis() else 0L
        )
        database.accountabilityDao().insertOrUpdateAccountabilityPartner(updated)

        val actionMsg = if (granted) {
            "Authentication confirmed for ${current.partnerName}! Remote control activated bi-directionally."
        } else {
            "Control request declined/revoked for ${current.partnerName}."
        }
        notificationHelper.sendAccountabilityAlert(current.partnerName, actionMsg)
    }

    suspend fun startPeerSessionTimer(partnerId: Long, minutes: Int) {
        val current = database.accountabilityDao().getPartnerById(partnerId) ?: return
        if (!current.isPermissionGrantedByMe) {
            notificationHelper.sendAccountabilityAlert(current.partnerName, "Cannot start timer: Permission not granted by device owner.")
            return
        }
        val updated = current.copy(
            allowedSessionMinutes = minutes,
            sessionTimerStartMs = System.currentTimeMillis(),
            isSessionActive = true,
            isSessionLockedByPeer = false
        )
        database.accountabilityDao().insertOrUpdateAccountabilityPartner(updated)
        trackingManager.disableStrictLock()
        notificationHelper.sendAccountabilityAlert(
            current.partnerName,
            "⏱️ $minutes-Minute Reels & Shorts session timer granted by ${current.partnerName}! Timer is ticking."
        )
    }

    suspend fun deletePartner(partnerId: Long) {
        database.accountabilityDao().deletePartner(partnerId)
    }

    suspend fun sendNudgeNotification(partnerName: String) {
        notificationHelper.sendAccountabilityAlert(
            partnerName,
            "$partnerName sent a nudge: 'Time to step away from short-form videos!'"
        )
    }

    suspend fun issueLockoutNotification(partnerId: Long, partnerName: String) {
        val current = database.accountabilityDao().getPartnerById(partnerId)
        if (current != null) {
            val updated = current.copy(
                isSessionActive = false,
                isSessionLockedByPeer = true
            )
            database.accountabilityDao().insertOrUpdateAccountabilityPartner(updated)
        }
        trackingManager.enableStrictLock(1) // 1-hour strict lock on Reels/Shorts
        notificationHelper.sendAccountabilityAlert(
            partnerName,
            "🔒 Remote Lockout issued by $partnerName! Instagram Reels & YouTube Shorts locked."
        )
    }

    suspend fun grantExtensionNotification(partnerId: Long, partnerName: String, extraMins: Int) {
        val current = database.accountabilityDao().getPartnerById(partnerId)
        if (current != null) {
            val updated = current.copy(
                allowedSessionMinutes = current.allowedSessionMinutes + extraMins,
                isSessionActive = true,
                isSessionLockedByPeer = false
            )
            database.accountabilityDao().insertOrUpdateAccountabilityPartner(updated)
        }
        trackingManager.disableStrictLock()
        notificationHelper.sendAccountabilityAlert(
            partnerName,
            "➕ +$extraMins Minutes extra screen time approved by $partnerName."
        )
    }
}

