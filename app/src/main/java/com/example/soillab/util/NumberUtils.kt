package com.example.soillab.util

import android.text.InputFilter
import android.text.Spanned
import android.widget.TextView
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.util.Locale

/**
 * Global utility for enforcing English digits (0-9) across the application.
 */
object NumberUtils {

    private val englishLocale = Locale.US

    /**
     * Formats any numeric value to a string using English digits.
     * Use this for all UI displays.
     */
    fun format(number: Any?, decimalPlaces: Int = 2): String {
        if (number == null) return ""
        
        val symbols = DecimalFormatSymbols(englishLocale)
        val pattern = if (decimalPlaces > 0) {
            "#,##0." + "#".repeat(decimalPlaces)
        } else {
            "#,##0"
        }
        val df = DecimalFormat(pattern, symbols)
        
        return try {
            when (number) {
                is Number -> df.format(number.toDouble())
                is String -> number.toDoubleOrNull()?.let { df.format(it) } ?: number.toEnglishDigits()
                else -> number.toString().toEnglishDigits()
            }
        } catch (e: Exception) {
            number.toString().toEnglishDigits()
        }
    }

    /**
     * Formats a percentage value using English digits.
     */
    fun formatPercent(value: Double, decimalPlaces: Int = 1): String {
        val symbols = DecimalFormatSymbols(englishLocale)
        val pattern = "0." + "#".repeat(decimalPlaces) + "%"
        val df = DecimalFormat(pattern, symbols)
        return df.format(value / 100.0)
    }

    /**
     * Converts all Arabic/Indic digits (٠-٩) in a string to English digits (0-9).
     */
    fun convertToEnglishDigits(input: String?): String {
        if (input == null) return ""
        val arabicDigits = charArrayOf('٠', '١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩')
        val englishDigits = charArrayOf('0', '1', '2', '3', '4', '5', '6', '7', '8', '9')
        var result: String = input
        for (i in 0..9) {
            result = result.replace(arabicDigits[i], englishDigits[i])
        }
        return result
    }
}

/**
 * Extension function for Strings to convert Arabic digits to English.
 */
fun String.toEnglishDigits(): String = NumberUtils.convertToEnglishDigits(this)

/**
 * Extension function for TextView (and subclasses like Button, EditText) to enforce English digits.
 */
fun TextView.enforceEnglishDigits() {
    this.text = this.text?.toString()?.toEnglishDigits()
}

/**
 * InputFilter for EditText to automatically convert Arabic digits to English during typing.
 */
class EnglishDigitsInputFilter : InputFilter {
    override fun filter(
        source: CharSequence?,
        start: Int,
        end: Int,
        dest: Spanned?,
        dstart: Int,
        dend: Int
    ): CharSequence? {
        if (source == null) return null
        val converted = source.subSequence(start, end).toString().toEnglishDigits()
        // If no change, return null to accept original
        return if (converted == source.subSequence(start, end).toString()) null else converted
    }
}
