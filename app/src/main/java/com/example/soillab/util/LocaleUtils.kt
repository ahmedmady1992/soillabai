package com.example.soillab.util

import android.content.Context
import java.text.NumberFormat
import java.util.Locale

/**
 * Utility object for Locale related helper methods.
 * Note: Core language switching logic has been moved to LocaleManager.
 */
object LocaleUtils {

    fun getEnglishNumberFormat(): NumberFormat {
        return NumberFormat.getInstance(Locale.US)
    }

    // Kept for backward compatibility if needed, but redirects to new logic or just returns default
    fun getLanguage(context: Context): String {
        return Locale.getDefault().language
    }
}
