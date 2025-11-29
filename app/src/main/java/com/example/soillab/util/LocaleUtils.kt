package com.example.soillab.util

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.os.Build
import android.os.LocaleList
import java.text.NumberFormat
import java.util.Locale

object LocaleUtils {

    private const val PREFS_NAME = "soil_lab_prefs"
    private const val KEY_LANGUAGE = "app_language"
    private const val KEY_LANGUAGE_SELECTED = "app_language_selected"
    private const val DEFAULT_LANGUAGE = "en"

    fun onAttach(context: Context): Context {
        val lang = getPersistedData(context, Locale.getDefault().language)
        // Just update resources, do NOT persist/overwrite user preference here
        return updateResources(context, lang)
    }

    fun getLanguage(context: Context): String {
        return getPersistedData(context, Locale.getDefault().language)
    }
    
    fun isLanguageSelected(context: Context): Boolean {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getBoolean(KEY_LANGUAGE_SELECTED, false)
    }
    
    fun setLanguageSelected(context: Context, isSelected: Boolean = true) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Use commit() to ensure it's saved immediately before any recreation
        prefs.edit().putBoolean(KEY_LANGUAGE_SELECTED, isSelected).commit()
    }

    fun setLocale(context: Context, language: String): Context {
        persist(context, language)
        return updateResources(context, language)
    }

    private fun updateResources(context: Context, language: String): Context {
        val locale = Locale(language)
        Locale.setDefault(locale)

        val resources = context.resources
        val configuration = Configuration(resources.configuration)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            configuration.setLocale(locale)
            val localeList = LocaleList(locale)
            LocaleList.setDefault(localeList)
            configuration.setLocales(localeList)
        } else {
            configuration.locale = locale
        }

        return context.createConfigurationContext(configuration)
    }

    private fun getPersistedData(context: Context, defaultLanguage: String): String {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE, defaultLanguage) ?: defaultLanguage
    }

    private fun persist(context: Context, language: String?) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        // Use commit() to ensure sync write
        prefs.edit().putString(KEY_LANGUAGE, language).commit()
    }

    fun getEnglishNumberFormat(): NumberFormat {
        return NumberFormat.getInstance(Locale.US)
    }
}