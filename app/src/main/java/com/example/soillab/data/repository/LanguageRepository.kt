package com.example.soillab.data.repository

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.soillab.util.Language
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

@Singleton
class LanguageRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val LANGUAGE_KEY = stringPreferencesKey("app_language")

    // Expose language as a Hot Flow
    val languageFlow: Flow<Language> = context.dataStore.data
        .map { preferences ->
            val code = preferences[LANGUAGE_KEY] ?: getDefaultLanguageCode()
            Language.getByCode(code)
        }

    private fun getDefaultLanguageCode(): String {
        val systemLocale = context.resources.configuration.locales[0]
        return if (systemLocale.language == "ar") {
            Language.ARABIC.code
        } else {
            Language.ENGLISH.code
        }
    }

    suspend fun setLanguage(language: Language) {
        context.dataStore.edit { preferences ->
            preferences[LANGUAGE_KEY] = language.code
        }
    }
}
