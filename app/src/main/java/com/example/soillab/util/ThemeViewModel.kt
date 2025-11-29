package com.example.soillab.util

import android.app.Application
import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

// تعريف DataStore كـ Extension Property (يتم إنشاؤه مرة واحدة)
private val Context.themeDataStore: DataStore<Preferences> by preferencesDataStore(name = "theme_settings")

// تعريف أوضاع الثيم
enum class ThemeMode(val value: Int) {
    SYSTEM(0), LIGHT(1), DARK(2);

    companion object {
        fun from(value: Int) = values().find { it.value == value } ?: SYSTEM
    }
}

@HiltViewModel
class ThemeViewModel @Inject constructor(
    application: Application
) : AndroidViewModel(application) {

    private val dataStore = application.themeDataStore
    private val THEME_MODE_KEY = intPreferencesKey("theme_mode")

    // الحالة الحالية للثيم (System, Light, Dark)
    val currentThemeMode: StateFlow<ThemeMode> = dataStore.data
        .map { preferences ->
            val modeValue = preferences[THEME_MODE_KEY] ?: ThemeMode.SYSTEM.value
            ThemeMode.from(modeValue)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = ThemeMode.SYSTEM
        )

    // --- توافق مع واجهة المستخدم القديمة (SettingsScreen) ---

    // تحويل الحالة إلى Boolean لاستخدامها في الـ Switch
    val isDarkTheme: StateFlow<Boolean> = currentThemeMode
        .map { it == ThemeMode.DARK }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = false
        )

    // دالة التبديل البسيطة (بين الفاتح والداكن)
    fun toggleTheme() {
        val newMode = if (currentThemeMode.value == ThemeMode.DARK) ThemeMode.LIGHT else ThemeMode.DARK
        setThemeMode(newMode)
    }
    // -------------------------------------------------------

    // دالة لتعيين وضع محدد
    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[THEME_MODE_KEY] = mode.value
            }
        }
    }
}