package com.example.soillab.util

import android.content.Context
import android.content.res.Configuration
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.example.soillab.data.repository.LanguageRepository
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LocaleManagerEntryPoint {
    fun localeManager(): LocaleManager
}

@Singleton
class LocaleManager @Inject constructor(
    private val repository: LanguageRepository
) {
    // Current cached language to prevent redundant updates
    private var cachedLanguageCode: String? = null

    /**
     * Call this in Application.onCreate() to sync state at startup
     */
    fun initialize(scope: CoroutineScope) {
        scope.launch(Dispatchers.Main) {
            // Get initial language from DataStore
            val language = repository.languageFlow.first()
            cachedLanguageCode = language.code
            applyLocale(language.code)
        }
    }

    /**
     * Explicitly update the language and persist it
     */
    fun updateLanguage(language: Language, scope: CoroutineScope) {
        if (cachedLanguageCode == language.code) return
        
        cachedLanguageCode = language.code
        
        // Apply immediately
        applyLocale(language.code)
        
        // Persist
        scope.launch(Dispatchers.IO) {
            repository.setLanguage(language)
        }
    }

    private fun applyLocale(code: String) {
        val appLocale = LocaleListCompat.forLanguageTags(code)
        AppCompatDelegate.setApplicationLocales(appLocale)
    }

    /**
     * Gets the current effective language code from Delegate
     */
    fun getEffectiveLanguageCode(): String {
        val locales = AppCompatDelegate.getApplicationLocales()
        return if (!locales.isEmpty) {
            locales.get(0)?.language ?: cachedLanguageCode ?: getSystemLanguageFallback()
        } else {
            cachedLanguageCode ?: getSystemLanguageFallback()
        }
    }

    private fun getSystemLanguageFallback(): String {
        // Match the logic in LanguageRepository
        val systemLocale = java.util.Locale.getDefault()
        return if (systemLocale.language == "ar") Language.ARABIC.code else Language.ENGLISH.code
    }

    /**
     * Wraps context with the correct locale and layout direction
     */
    fun getLocalizedContext(baseContext: Context): Context {
        val code = getEffectiveLanguageCode()
        val locale = Locale(code)
        Locale.setDefault(locale)

        val config = Configuration(baseContext.resources.configuration)
        config.setLocale(locale)
        config.setLayoutDirection(locale)

        // Important for modern Android to ensure the context uses the correct resources
        return baseContext.createConfigurationContext(config)
    }
}
