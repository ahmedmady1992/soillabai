package com.example.soillab.ui.theme

import android.app.Activity
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

// --- (تحديث) لوحة الألوان الداكنة الجديدة (True Dark Mode) ---
private val DarkAppColorScheme = darkColorScheme(
    primary = ProfessionalYellow,           // اللون الأساسي (أصفر/ذهبي)
    onPrimary = TextOnYellow,               // النص على الأزرار الصفراء (داكن)
    background = AppDarkBackground,         // الخلفية الأغمق (خلف البطاقة الرئيسية)
    onBackground = TextOnDark,              // النص على الخلفية الداكنة

    surface = AppDarkSurface,               // سطح الأشرطة (العلوي والسفلي) - داكن
    onSurface = TextOnDark,                 // النص والأيقونات على الأشرطة الداكنة

    // سطح البطاقات ومناطق المحتوى
    surfaceVariant = AppDarkSurfaceVariant,     // البطاقات (DataPanel, Report Cards)
    onSurfaceVariant = TextOnDark,              // النص على البطاقات (أبيض فاتح)

    outline = TextOnDarkMuted,              // لون الخطوط وحقول الإدخال غير النشطة
    error = Red500,                         // لون الخطأ
    // ... يمكن تحديد باقي الألوان (secondary, tertiary) إذا لزم الأمر
)
// --- نهاية التحديث ---

@Composable
fun SoilLabTheme(
    content: @Composable () -> Unit
) {
    // --- (تحديث) فرض استخدام الثيم الداكن الجديد دائمًا ---
    val colorScheme = DarkAppColorScheme
    // --- نهاية التحديث ---

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            // --- (تحديث) جعل شريط الحالة داكنًا ليتناسب مع الشريط العلوي الداكن ---
            window.statusBarColor = colorScheme.surface.toArgb() // استخدام لون السطح الداكن
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = false // الأيقونات بيضاء
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
