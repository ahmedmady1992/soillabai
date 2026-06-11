package com.soilmaster.lab.ui

import androidx.lifecycle.ViewModel
import com.soilmaster.lab.ui.auth.UserManager
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userManager: UserManager
) : ViewModel() {
    val currentUser = userManager.currentUser
    
    fun logout() {
        userManager.logout()
    }
}
