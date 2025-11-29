package com.example.soillab

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

/**
 * نقطة دخول التطبيق.
 * العلامة @HiltAndroidApp ضرورية لتفعيل Hilt وتوليد المكونات الأساسية.
 * قمنا بحذف AppContainer لأن Hilt سيتولى المهمة الآن.
 */
@HiltAndroidApp
class SoilLabApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        // لم نعد بحاجة لتهيئة container يدوياً هنا
        // Hilt يقوم بذلك تلقائياً
    }
}