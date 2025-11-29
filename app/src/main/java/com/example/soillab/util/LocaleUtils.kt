package com.example.soillab.util

import android.content.Context
import android.content.SharedPreferences
import android.content.res.Configuration
import android.content.res.Resources
import android.os.Build
import android.os.LocaleList
import java.text.NumberFormat
import java.util.Locale

/**
 * A utility class to handle Locale changes and Context wrapping.
 * This ensures that the app language is applied correctly across different Android versions.
 */
object LocaleUtils {

    private const val PREFS_NAME = "soil_lab_prefs"
    private const val KEY_LANGUAGE = "app_language"

    fun setLocale(context: Context): Context {
        val savedLanguage = getSavedLanguage(context)
        return updateResources(context, savedLanguage)
    }

    fun setNewLocale(context: Context, language: String) {
        persistLanguage(context, language)
        updateResources(context, language)
    }

    fun getSavedLanguage(context: Context): String {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_LANGUAGE, "en") ?: "en" // Default to English
    }

    private fun persistLanguage(context: Context, language: String) {
        val prefs: SharedPreferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        prefs.edit().putString(KEY_LANGUAGE, language).apply()
    }

    private fun updateResources(context: Context, language: String): Context {
        val locale = Locale(language)
        Locale.setDefault(locale)

        val res: Resources = context.resources
        val config = Configuration(res.configuration)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            val localeList = LocaleList(locale)
            LocaleList.setDefault(localeList)
            config.setLocales(localeList)
        } else {
            @Suppress("DEPRECATION")
            config.setLocale(locale)
        }

        // Layout Direction (RTL/LTR) logic
        config.setLayoutDirection(locale)

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N_MR1) {
            context.createConfigurationContext(config)
        } else {
            @Suppress("DEPRECATION")
            res.updateConfiguration(config, res.displayMetrics)
            context
        }
    }

    fun isRtl(context: Context): Boolean {
        val locale = Locale(getSavedLanguage(context))
        return android.text.TextUtils.getLayoutDirectionFromLocale(locale) == android.view.View.LAYOUT_DIRECTION_RTL
    }

    /**
     * يوفر كائن NumberFormat مهيأ دائمًا للغة الإنجليزية (الولايات المتحدة)
     * لضمان عرض الأرقام باللغة الإنجليزية بغض النظر عن لغة التطبيق.
     */
    fun getEnglishNumberFormat(): NumberFormat {
        return NumberFormat.getInstance(Locale.US)
    }

    /**
     * ينسق رقمًا باستخدام Locale.US لضمان عرض الأرقام باللغة الإنجليزية.
     * @param number الرقم المراد تنسيقه.
     * @return السلسلة المنسقة باللغة الإنجليزية.
     */
    fun formatNumberToEnglish(number: Number): String {
        return getEnglishNumberFormat().format(number)
    }
}