package com.example.soillab.util

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LanguageViewModel @Inject constructor(
    application: Application
) : AndroidViewModel(application) {

    private val context = application.applicationContext

    private val _currentLanguage = MutableStateFlow(LocaleUtils.getSavedLanguage(context))
    val currentLanguage: StateFlow<String> = _currentLanguage.asStateFlow()

    fun setLanguage(languageCode: String) {
        if (_currentLanguage.value != languageCode) {
            LocaleUtils.setNewLocale(context, languageCode)
            _currentLanguage.value = languageCode
            // Note: The Activity observing this flow should handle the recreation
        }
    }

    fun isArabic(): Boolean {
        return _currentLanguage.value == "ar"
    }
}