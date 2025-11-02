package com.example.soillab.util

import android.app.Application
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.soillab.data.reportsDataStore // استيراد DataStore extension
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Locale

/**
 * ViewModel لإدارة حالة اللغة في التطبيق.
 * يرث من AndroidViewModel للوصول إلى سياق التطبيق (Application)
 * وهو ضروري للوصول إلى DataStore.
 */
class LanguageViewModel(application: Application) : AndroidViewModel(application) {

    // الوصول إلى DataStore باستخدام سياق التطبيق
    private val dataStore = application.reportsDataStore

    // تعريف المفتاح الذي سيتم تخزين اللغة تحته في DataStore
    private companion object {
        val LANGUAGE_KEY = stringPreferencesKey("app_language")
    }

    // دالة مساعدة لتحديد اللغة الافتراضية (الإنجليزية "en" ما لم تكن لغة الجهاز "ar")
    private fun getDefaultLanguage(): String {
        return Locale.getDefault().language.takeIf { it == "ar" } ?: "en"
    }

    // 1. StateFlow خاص داخلي لتخزين اللغة الحالية
    private val _currentLanguage = MutableStateFlow(getDefaultLanguage())
    // 2. StateFlow عام للقراءة فقط لمراقبة اللغة من واجهات المستخدم (UI)
    val currentLanguage = _currentLanguage.asStateFlow()

    init {
        // 3. عند بدء تشغيل ViewModel، قم بقراءة اللغة المحفوظة من DataStore
        viewModelScope.launch {
            val savedLanguage = dataStore.data
                .map { preferences ->
                    preferences[LANGUAGE_KEY] ?: getDefaultLanguage() // استخدم اللغة الافتراضية إذا لم يتم العثور على شيء
                }
                .first() // اقرأ القيمة مرة واحدة عند البدء
            _currentLanguage.value = savedLanguage // تحديث الحالة بالقيمة المحفوظة
        }
    }

    /**
     * دالة لتغيير اللغة الحالية وحفظ الاختيار الجديد في DataStore.
     * @param language الرمز اللغوي الجديد (مثل "en" أو "ar").
     */
    fun setLanguage(language: String) {
        viewModelScope.launch {
            // 1. حفظ اللغة الجديدة في DataStore
            dataStore.edit { preferences ->
                preferences[LANGUAGE_KEY] = language
            }
            // 2. تحديث الحالة الحالية في StateFlow (لتحديث واجهة المستخدم فورًا)
            _currentLanguage.value = language
        }
    }
}
