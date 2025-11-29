package com.example.soillab.util

import android.content.Context
import android.content.res.Configuration
import java.text.NumberFormat
import java.util.Locale

/**
 * 🟢 (ملف جديد تم إنشاؤه)
 * هذا الكائن المساعد مسؤول عن فرض تغيير اللغة على مستوى التطبيق.
 */
object LocaleUtils {

    /**
     * يقوم بتحديث سياق (Context) التطبيق لاستخدام اللغة المحددة.
     * @param context سياق التطبيق.
     * @param language الرمز اللغوي (مثل "en" أو "ar").
     */
    fun setLocale(context: Context, language: String) {
        val locale = Locale(language)
        // Removed Locale.setDefault(locale) to prevent global number formatting changes.

        val resources = context.resources
        val config = Configuration(resources.configuration)
        config.setLocale(locale) // Set the display locale for text.

        // تحديث إعدادات التطبيق
        resources.updateConfiguration(config, resources.displayMetrics)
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
