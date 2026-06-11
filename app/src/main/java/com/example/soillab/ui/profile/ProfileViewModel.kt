package com.example.soillab.ui.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.UserProfile
import com.example.soillab.repository.ProfileRepository
import com.example.soillab.ui.auth.UserManager
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val profileRepository: ProfileRepository,
    private val userManager: UserManager
) : ViewModel() {

    val profileState: StateFlow<UserProfile?> = profileRepository.userProfile

    private val _isSaving = MutableStateFlow(false)
    val isSaving = _isSaving.asStateFlow()

    fun updateProfile(profile: UserProfile) {
        viewModelScope.launch {
            _isSaving.value = true
            try {
                profileRepository.updateProfile(profile)
            } catch (e: Exception) {
                // Handle error
            } finally {
                _isSaving.value = false
            }
        }
    }

    fun saveProfile() {
        // Saving is now handled within updateProfile for real-time reactivity
        // But we can keep this for manual triggers if needed
    }

    fun logout() {
        userManager.logout()
    }
}
