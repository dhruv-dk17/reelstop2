package com.example.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.model.AccountabilityPartner
import com.example.repository.AccountabilityRepository
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class AccountabilityViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AccountabilityRepository(application)

    val partnersState: StateFlow<List<AccountabilityPartner>> = repository.allPartners
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val myDevicePairingCode: String = "MYDEV-" + ((1000..9999).random()) + "-PEER"

    fun pairWithCode(code: String, partnerName: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val success = repository.pairWithCode(code, partnerName)
            onResult(success)
        }
    }

    fun setPermissionConsent(partnerId: Long, granted: Boolean) {
        viewModelScope.launch {
            repository.setPermissionConsent(partnerId, granted)
        }
    }

    fun updatePartnerConfig(updatedPartner: AccountabilityPartner) {
        viewModelScope.launch {
            repository.saveAccountabilityPartner(updatedPartner.copy(lastSyncTime = System.currentTimeMillis()))
        }
    }

    fun removePartner(partnerId: Long) {
        viewModelScope.launch {
            repository.deletePartner(partnerId)
        }
    }

    fun sendNudge(partnerName: String) {
        repository.sendNudgeNotification(partnerName)
    }

    fun issueLockout(partnerName: String) {
        repository.issueLockoutNotification(partnerName)
    }

    fun grantExtension(partnerName: String) {
        repository.grantExtensionNotification(partnerName)
    }
}

