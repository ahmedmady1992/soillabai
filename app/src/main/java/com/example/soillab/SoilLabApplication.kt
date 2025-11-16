package com.example.soillab

import android.app.Application
import com.example.soillab.di.AppContainer
import com.example.soillab.di.AppDataContainer

/**
 * 🟢 (ملف جديد)
 * هذا هو كلاس التطبيق الرئيسي.
 * يجب عليك أيضاً إضافته إلى ملف AndroidManifest.xml
 * android:name=".SoilLabApplication"
 */
class SoilLabApplication : Application() {

    /**
     * حاوية الاعتماديات (DI Container) للتطبيق.
     * سيتم استخدامها من قبل AppViewModelProvider للوصول إلى
     * reportRepository و dataStore.
     */
    lateinit var container: AppContainer

    override fun onCreate() {
        super.onCreate()
        // تهيئة الحاوية عند بدء تشغيل التطبيق
        container = AppDataContainer(this)
    }
}