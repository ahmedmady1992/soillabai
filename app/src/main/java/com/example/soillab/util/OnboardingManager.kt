package com.example.soillab.util

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

val Context.onboardingDataStore by preferencesDataStore(name = "onboarding_preferences")

@Singleton
class OnboardingManager @Inject constructor(@ApplicationContext private val context: Context) {

    companion object {
        val SIDEBAR_ONBOARDING_SHOWN = booleanPreferencesKey("sidebar_onboarding_shown")
        val MAP_ONBOARDING_SHOWN = booleanPreferencesKey("map_onboarding_shown")
        val TESTS_ONBOARDING_SHOWN = booleanPreferencesKey("tests_onboarding_shown")
    }

    val sidebarOnboardingShown: Flow<Boolean> = context.onboardingDataStore.data
        .map { preferences ->
            preferences[SIDEBAR_ONBOARDING_SHOWN] ?: false
        }

    val mapOnboardingShown: Flow<Boolean> = context.onboardingDataStore.data
        .map { preferences ->
            preferences[MAP_ONBOARDING_SHOWN] ?: false
        }

    val testsOnboardingShown: Flow<Boolean> = context.onboardingDataStore.data
        .map { preferences ->
            preferences[TESTS_ONBOARDING_SHOWN] ?: false
        }

    suspend fun markSidebarOnboardingShown(shown: Boolean) {
        context.onboardingDataStore.edit { preferences ->
            preferences[SIDEBAR_ONBOARDING_SHOWN] = shown
        }
    }

    suspend fun markMapOnboardingShown(shown: Boolean) {
        context.onboardingDataStore.edit { preferences ->
            preferences[MAP_ONBOARDING_SHOWN] = shown
        }
    }

    suspend fun markTestsOnboardingShown(shown: Boolean) {
        context.onboardingDataStore.edit { preferences ->
            preferences[TESTS_ONBOARDING_SHOWN] = shown
        }
    }
}
