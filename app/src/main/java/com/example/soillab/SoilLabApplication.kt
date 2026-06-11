package com.example.soillab

import android.app.Application
import android.os.StrictMode
import android.util.Log
import androidx.hilt.work.HiltWorkerFactory
import androidx.viewbinding.BuildConfig
import androidx.work.*
import com.example.soillab.sync.SyncWorker
import com.example.soillab.util.LocaleManager
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.maps.MapsInitializer
import com.google.firebase.FirebaseApp
import com.google.firebase.appcheck.FirebaseAppCheck
import com.google.firebase.appcheck.debug.DebugAppCheckProviderFactory
import com.google.firebase.appcheck.playintegrity.PlayIntegrityAppCheckProviderFactory
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit
import javax.inject.Inject

import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn

@EntryPoint
@InstallIn(SingletonComponent::class)
interface WorkerFactoryEntryPoint {
    fun workerFactory(): HiltWorkerFactory
}

/**
 * The entry point of the application.
 * The @HiltAndroidApp annotation is necessary to enable Hilt and generate the necessary components.
 */
@HiltAndroidApp
class SoilLabApplication : Application(), Configuration.Provider {

    @Inject
    lateinit var localeManager: LocaleManager

    override val workManagerConfiguration: Configuration
        get() {
            val factory = EntryPointAccessors.fromApplication(
                this,
                WorkerFactoryEntryPoint::class.java
            ).workerFactory()
            return Configuration.Builder()
                .setWorkerFactory(factory)
                .build()
        }

    override fun onCreate() {
        Log.d("SoilLabApp", "onCreate: Application Starting")
        super.onCreate()

        // Initialize Firebase properly
        if (FirebaseApp.getApps(this).isEmpty()) {
            FirebaseApp.initializeApp(this)
        }

        // Heavy initializations moved to background thread
        CoroutineScope(Dispatchers.Default).launch {
            Log.d("SoilLabApp", "Background init: Starting")
            val firebaseAppCheck = FirebaseAppCheck.getInstance()
            firebaseAppCheck.installAppCheckProviderFactory(
                if (com.example.soillab.BuildConfig.DEBUG) {
                    DebugAppCheckProviderFactory.getInstance()
                } else {
                    PlayIntegrityAppCheckProviderFactory.getInstance()
                }
            )

            MobileAds.initialize(this@SoilLabApplication) {}

            // Pre-warm Maps SDK to reduce 1st-load latency
            MapsInitializer.initialize(this@SoilLabApplication, MapsInitializer.Renderer.LATEST) {
                Log.d("SoilLabApp", "Maps SDK Pre-warmed (Renderer: $it)")
            }

            // Move WorkManager to background to avoid blocking Main during startup
            Log.d("SoilLabApp", "Background init: Scheduling SyncWorker")
            scheduleSyncWorker()
        }

        // Initialize LocaleManager to sync language settings immediately on Main
        Log.d("SoilLabApp", "onCreate: Initializing LocaleManager")
        localeManager.initialize(CoroutineScope(Dispatchers.Main))

        /*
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
        */
    }

    private fun scheduleSyncWorker() {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val syncRequest = PeriodicWorkRequestBuilder<SyncWorker>(4, TimeUnit.HOURS)
            .setConstraints(constraints)
            .build()

        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "SoilLabCloudSync",
            ExistingPeriodicWorkPolicy.KEEP,
            syncRequest
        )
    }
}
