package com.example.soillab

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.rememberNavController
import com.example.soillab.di.AppViewModelProvider
import com.example.soillab.project.ProjectViewModel
import com.example.soillab.ui.navigation.AppNavigation
import com.example.soillab.ui.theme.SoilLabTheme
import com.example.soillab.util.LanguageViewModel
import com.example.soillab.util.LocaleUtils
import com.example.soillab.util.ThemeMode
import com.example.soillab.util.ThemeViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val languageViewModel: LanguageViewModel = viewModel(factory = AppViewModelProvider.Factory)
            val themeViewModel: ThemeViewModel = viewModel(factory = AppViewModelProvider.Factory)

            val language by languageViewModel.currentLanguage.collectAsState()
            val themeMode by themeViewModel.currentThemeMode.collectAsState()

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
                    // إنشاء NavController هنا
                    val navController = rememberNavController()
                    // إنشاء ViewModel المشترك للمشاريع هنا لضمان بقائه حياً
                    val projectViewModel: ProjectViewModel = viewModel(factory = AppViewModelProvider.Factory)

                    // استدعاء نظام التوجيه الجديد
                    AppNavigation(
                        navController = navController,
                        projectViewModel = projectViewModel
                    )
                }
            }
        }
    }
}