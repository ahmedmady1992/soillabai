package com.example.soillab

import android.content.Context
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.navigation.compose.rememberNavController
import com.example.soillab.ui.navigation.AppNavigation
import com.example.soillab.ui.auth.UserManager
import com.example.soillab.ui.theme.SoilLabTheme
import com.example.soillab.util.LanguageViewModel
import com.example.soillab.util.LocaleManagerEntryPoint
import dagger.hilt.android.AndroidEntryPoint
import dagger.hilt.android.EntryPointAccessors
import javax.inject.Inject

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Rational
import androidx.navigation.NavHostController
import com.example.soillab.service.FloatingBubbleService
import com.example.soillab.ui.MainTab

import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.flow.collect

import android.util.Log
import com.google.android.gms.ads.MobileAds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {

    private val languageViewModel: LanguageViewModel by viewModels()
    private var currentTab = MainTab.TEST_HUB

    @Inject
    lateinit var userManager: UserManager

    override fun attachBaseContext(newBase: Context) {
        try {
            // Use newBase directly if applicationContext is null (startup phase)
            val appContext = newBase.applicationContext ?: newBase
            val entryPoint = EntryPointAccessors.fromApplication(
                appContext,
                LocaleManagerEntryPoint::class.java
            )
            val manager = entryPoint.localeManager()
            super.attachBaseContext(manager.getLocalizedContext(newBase))
        } catch (e: Exception) {
            Log.e("MainActivity", "attachBaseContext: Error wrapping locale", e)
            super.attachBaseContext(newBase)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        Log.d("MainActivity", "onCreate: Starting")
        super.onCreate(savedInstanceState)
        
        // Stage 6: Request overlay permission for floating bubble (delayed to avoid ANR)
        lifecycleScope.launch {
            Log.d("MainActivity", "Overlay check: waiting 2s")
            delay(2000)
            try {
                if (!Settings.canDrawOverlays(this@MainActivity)) {
                    Log.d("MainActivity", "Overlay check: Requesting permission")
                    val intent = Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    startActivity(intent)
                } else {
                    Log.d("MainActivity", "Overlay check: Already granted")
                }
            } catch (e: Exception) {
                Log.e("MainActivity", "Overlay check: Error", e)
            }
        }

        // Android 13+ Notification Permission Request
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 101)
            }
        }

        Log.d("MainActivity", "onCreate: Setting Content")
        setContent {
            // Observe the language state to trigger recomposition if needed
            val currentLanguage by languageViewModel.currentLanguage.collectAsState()

            SoilLabTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    val navController = rememberNavController()
                    AppNavigation(
                        navController = navController,
                        userManager = userManager
                    )
                }
            }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            // If on Map tab, enter PiP
            if (currentTab == MainTab.DASHBOARD) {
                val params = PictureInPictureParams.Builder()
                    .setAspectRatio(Rational(1, 1))
                    .build()
                enterPictureInPictureMode(params)
            } else {
                // Otherwise, start floating bubble if permission granted
                if (Settings.canDrawOverlays(this)) {
                    val intent = Intent(this, FloatingBubbleService::class.java)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        startForegroundService(intent)
                    } else {
                        startService(intent)
                    }
                }
            }
        }
    }

    // Helper to update current tab from Compose
    fun updateCurrentTab(tab: MainTab) {
        currentTab = tab
    }
}
