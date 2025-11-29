package com.example.soillab.util

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LanguageViewModel @Inject constructor(
    application: Application
) : AndroidViewModel(application) {

    private val _currentLanguage = MutableStateFlow(LocaleUtils.getLanguage(application))
    val currentLanguage: StateFlow<String> = _currentLanguage

    private val _isLanguageSelected = MutableStateFlow(LocaleUtils.isLanguageSelected(application))
    val isLanguageSelected: StateFlow<Boolean> = _isLanguageSelected

    // SharedFlow to signal language change for UI to react (e.g., activity recreation)
    private val _languageChangedEvent = MutableSharedFlow<Unit>()
    val languageChangedEvent: SharedFlow<Unit> = _languageChangedEvent.asSharedFlow()

    fun setLanguage(language: String) {
        viewModelScope.launch {
            val context = getApplication<Application>().applicationContext
            LocaleUtils.setLocale(context, language)
            
            // Mark explicitly that the user has selected a language
            LocaleUtils.setLanguageSelected(context, true)

            _currentLanguage.value = language
            _isLanguageSelected.value = true
            _languageChangedEvent.emit(Unit) // Emit event after language change
        }
    }
}