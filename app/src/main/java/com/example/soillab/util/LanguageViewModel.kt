package com.example.soillab.util

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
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

    fun setLanguage(language: String) {
        viewModelScope.launch {
            val context = getApplication<Application>().applicationContext
            LocaleUtils.setLocale(context, language)
            _currentLanguage.value = language
            _isLanguageSelected.value = true
        }
    }
}