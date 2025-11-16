package com.example.soillab.util

import android.content.Context
import android.content.res.Configuration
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
        Locale.setDefault(locale)

        val resources = context.resources
        val config = Configuration(resources.configuration)
        config.setLocale(locale)

        // تحديث إعدادات التطبيق
        resources.updateConfiguration(config, resources.displayMetrics)
    }
}