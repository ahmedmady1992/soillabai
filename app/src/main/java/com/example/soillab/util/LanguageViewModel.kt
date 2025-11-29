package com.example.soillab.util

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.reportsDataStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Locale

class LanguageViewModel(application: Application) : AndroidViewModel(application) {

    private val dataStore = application.reportsDataStore

    private companion object {
        val LANGUAGE_KEY = stringPreferencesKey("app_language")
    }

    // Default to English if no language is explicitly saved
    private fun getDefaultAppLanguage(): String {
        return "en"
    }

    private val _currentLanguage = MutableStateFlow(getDefaultAppLanguage())
    val currentLanguage = _currentLanguage.asStateFlow()

    private val _languageChanged = MutableStateFlow(false)
    val languageChanged = _languageChanged.asStateFlow()


    init {
        viewModelScope.launch {
            val savedLanguage = dataStore.data
                .map { preferences ->
                    preferences[LANGUAGE_KEY] ?: getDefaultAppLanguage()
                }
                .first()
            _currentLanguage.value = savedLanguage
            // Apply the saved language to the app's configuration
            LocaleUtils.setLocale(getApplication(), savedLanguage)
        }
    }

    fun setLanguage(language: String) {
        viewModelScope.launch {
            dataStore.edit { preferences ->
                preferences[LANGUAGE_KEY] = language
            }
            _currentLanguage.value = language
            _languageChanged.value = true // Signal that language has changed
            // Apply the newly selected language to the app's configuration immediately
            LocaleUtils.setLocale(getApplication(), language)
        }
    }

    fun onLanguageChangeConsumed() {
        _languageChanged.value = false
    }
}
