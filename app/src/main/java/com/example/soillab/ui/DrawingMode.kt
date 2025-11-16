package com.example.soillab.ui

/**
 * 🟢 التعريف الموحد لـ DrawingMode
 * استخدم هذا الـ Enum في جميع أنحاء التطبيق (UI و ViewModel)
 */
enum class DrawingMode {
    NONE,
    POLYGON,
    MEASURE,
    RECTANGLE,
    CIRCLE,
    PIN
}