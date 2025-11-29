package com.example.soillab

import android.app.Application
import android.os.StrictMode
import androidx.viewbinding.BuildConfig
import com.example.soillab.util.LocaleManager
import com.google.android.gms.ads.MobileAds
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import javax.inject.Inject

/**
 * The entry point of the application.
 * The @HiltAndroidApp annotation is necessary to enable Hilt and generate the necessary components.
 */
@HiltAndroidApp
class SoilLabApplication : Application() {

    @Inject
    lateinit var localeManager: LocaleManager

    override fun onCreate() {
        super.onCreate()

        MobileAds.initialize(this) {}

        // Initialize LocaleManager to sync language settings immediately
        localeManager.initialize(CoroutineScope(Dispatchers.Main))

        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectDiskReads()
                    .detectDiskWrites()
                    .detectNetwork()
                    .penaltyLog()
                    .build()
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectLeakedSqlLiteObjects()
                    .detectLeakedClosableObjects()
                    .penaltyLog()
                    .build()
            )
        }
    }
}
