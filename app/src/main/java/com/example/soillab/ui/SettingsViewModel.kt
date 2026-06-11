package com.example.soillab.ui

import androidx.lifecycle.ViewModel
import com.example.soillab.ui.auth.UserManager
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
