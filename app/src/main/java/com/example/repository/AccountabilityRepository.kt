package com.example.repository

import android.content.Context
import com.example.data.local.ReelStopDatabase
import com.example.data.model.AccountabilityPartner
import com.example.service.NotificationHelper
import kotlinx.coroutines.flow.Flow

class AccountabilityRepository(context: Context) {
    private val database = ReelStopDatabase.getDatabase(context)
    private val notificationHelper = NotificationHelper(context)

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
            isPermissionGranted = false, // Permission consent step: user must explicitly grant permission
            lastSyncTime = System.currentTimeMillis()
        )

        database.accountabilityDao().insertOrUpdateAccountabilityPartner(newPartner)
        notificationHelper.sendAccountabilityAlert(cleanName, "New peer pairing created for $cleanName ($uniqueCode). Consent permission required before remote management activates.")
        return true
    }

    suspend fun setPermissionConsent(partnerId: Long, granted: Boolean) {
        val current = database.accountabilityDao().getPartnerById(partnerId) ?: return
        val updated = current.copy(
            isPermissionGranted = granted,
            permissionGrantTimestamp = if (granted) System.currentTimeMillis() else 0L
        )
        database.accountabilityDao().insertOrUpdateAccountabilityPartner(updated)

        val actionMsg = if (granted) "Permission GRANTED for ${current.partnerName}. Remote focus limits active!" else "Permission REVOKED for ${current.partnerName}."
        notificationHelper.sendAccountabilityAlert(current.partnerName, actionMsg)
    }

    suspend fun deletePartner(partnerId: Long) {
        database.accountabilityDao().deletePartner(partnerId)
    }

    fun sendNudgeNotification(partnerName: String) {
        notificationHelper.sendAccountabilityAlert(partnerName, "$partnerName sent you a break nudge: 'Time to step away from short-form videos!'")
    }

    fun issueLockoutNotification(partnerName: String) {
        notificationHelper.sendAccountabilityAlert(partnerName, "🔒 30-Minute Remote Lockout Challenge issued for $partnerName!")
    }

    fun grantExtensionNotification(partnerName: String) {
        notificationHelper.sendAccountabilityAlert(partnerName, "➕ 15-Minute Screen Time Extension approved for $partnerName.")
    }
}
