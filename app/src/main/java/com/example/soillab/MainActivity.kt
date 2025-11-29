package com.example.soillab

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.lifecycleScope
import androidx.navigation.compose.rememberNavController
import com.example.soillab.ui.navigation.AppNavigation
import com.example.soillab.ui.theme.SoilLabTheme
import com.example.soillab.util.LanguageViewModel
import com.example.soillab.util.LocaleUtils
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val languageViewModel: LanguageViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        // Core Logic: Apply the saved locale BEFORE the activity context is fully created.
        // This prevents crashes and ensures resources are loaded correctly.
        super.attachBaseContext(LocaleUtils.setLocale(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Observe language changes to trigger recreation
        // We do this manually because Config changes don't always trigger automatic Activity recreation for Locale in Compose
        lifecycleScope.launch {
            languageViewModel.currentLanguage.collect { language ->
                val currentSystemLoc = LocaleUtils.getSavedLanguage(this@MainActivity)
                if (language != currentSystemLoc) {
                    recreate()
                }
            }
        }

        setContent {
            // Collect theme/language state if needed for theme adjustments
            val currentLanguage by languageViewModel.currentLanguage.collectAsState()

            SoilLabTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    AppNavigation(navController = navController)
                }
            }
        }
    }
}