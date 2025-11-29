package com.example.soillab.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore

/**
 * ملف ملحق (Extension File) لإنشاء DataStore.
 *
 * هذا الكود ينشئ نسخة واحدة (singleton) من Preferences DataStore مرتبطة بسياق التطبيق.
 * اسم "reports_preferences" هو اسم الملف الفعلي الذي سيتم تخزين البيانات فيه على جهاز المستخدم.
 *
 * يتم استدعاء هذا المتغير (reportsDataStore) في TestReportRepository للوصول إلى البيانات المحفوظة.
 */
val Context.reportsDataStore: DataStore<Preferences> by preferencesDataStore(name = "reports_preferences")
