package com.example.soillab

import android.app.Application
import android.os.StrictMode
import androidx.viewbinding.BuildConfig
import dagger.hilt.android.HiltAndroidApp

/**
 * The entry point of the application.
 * The @HiltAndroidApp annotation is necessary to enable Hilt and generate the necessary components.
 */
@HiltAndroidApp
class SoilLabApplication : Application() {
    override fun onCreate() {
        super.onCreate()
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