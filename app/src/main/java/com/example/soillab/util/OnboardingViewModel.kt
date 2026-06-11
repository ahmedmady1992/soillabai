package com.example.soillab.util

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

data class OnboardingUiState(
    val showSidebarOnboarding: Boolean = true,
    val showMapOnboarding: Boolean = true,
    val showTestsOnboarding: Boolean = true
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val onboardingManager: OnboardingManager
) : ViewModel() {

    val uiState: StateFlow<OnboardingUiState> = onboardingManager.sidebarOnboardingShown
        .combine(onboardingManager.mapOnboardingShown) { sidebarShown, mapShown ->
            OnboardingUiState(showSidebarOnboarding = !sidebarShown, showMapOnboarding = !mapShown)
        }
        .combine(onboardingManager.testsOnboardingShown) { currentState, testsShown ->
            currentState.copy(showTestsOnboarding = !testsShown)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = OnboardingUiState()
        )

    fun markSidebarOnboardingShown(shown: Boolean) {
        viewModelScope.launch { onboardingManager.markSidebarOnboardingShown(shown) }
    }

    fun markMapOnboardingShown(shown: Boolean) {
        viewModelScope.launch { onboardingManager.markMapOnboardingShown(shown) }
    }

    fun markTestsOnboardingShown(shown: Boolean) {
        viewModelScope.launch { onboardingManager.markTestsOnboardingShown(shown) }
    }
}
