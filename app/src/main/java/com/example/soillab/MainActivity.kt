package com.example.soillab

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.navigation.compose.rememberNavController
import com.example.soillab.ui.navigation.AppNavigation
import com.example.soillab.ui.theme.SoilLabTheme
import com.example.soillab.util.LanguageViewModel
import com.example.soillab.util.LocaleUtils
import com.example.soillab.util.ThemeMode
import com.example.soillab.util.ThemeViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint // 🟢 هام جداً: تفعيل الحقن في الـ Activity
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            // 🟢 استخدام hiltViewModel() بدلاً من Factory
            val languageViewModel: LanguageViewModel = hiltViewModel()
            val themeViewModel: ThemeViewModel = hiltViewModel()

            val language by languageViewModel.currentLanguage.collectAsState()
            val themeMode by themeViewModel.currentThemeMode.collectAsState()
            val languageChanged by languageViewModel.languageChanged.collectAsState()

            val activity = (LocalContext.current as? Activity)
            LaunchedEffect(languageChanged) {
                if (languageChanged && activity != null) {
                    languageViewModel.onLanguageChangeConsumed()
                    activity.recreate()
                }
            }


            val isDarkTheme = when (themeMode) {
                ThemeMode.DARK -> true
                ThemeMode.LIGHT -> false
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
            }

            LocaleUtils.setLocale(LocalContext.current, language)

            SoilLabTheme(darkTheme = isDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    // لم نعد نمرر ProjectViewModel هنا، سيتم حقنه داخل AppNavigation عند الحاجة
                    AppNavigation(navController = navController)
                }
            }
        }
    }
}
