package com.example.soillab.util

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.repository.LanguageRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class LanguageViewModel @Inject constructor(
    private val localeManager: LocaleManager,
    private val repository: LanguageRepository
) : ViewModel() {

    // Always source the current language from the flow, but start with the effective system language
    val currentLanguage: StateFlow<String> = repository.languageFlow
        .map { it.code }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = localeManager.getEffectiveLanguageCode()
        )

    fun setLanguage(code: String) {
        val language = Language.getByCode(code)
        // Explicitly trigger update in manager
        localeManager.updateLanguage(language, viewModelScope)
    }
}
