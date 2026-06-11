package com.example.soillab.hydrometer.repo

import android.util.Log
import com.example.soillab.data.HydrometerDao
import com.example.soillab.data.HydrometerReadingEntity
import com.example.soillab.data.HydrometerResult
import com.example.soillab.data.HydrometerTest
import com.example.soillab.data.HydrometerTestDetails
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HydrometerRepository @Inject constructor(
    private val hydrometerDao: HydrometerDao,
    private val syncManager: FirestoreSyncManager
) {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    suspend fun getTestById(testId: String, userId: String): HydrometerTestDetails? {
        return hydrometerDao.getHydrometerTestWithDetails(testId, userId)
    }

    suspend fun saveTest(
        test: HydrometerTest,
        readings: List<HydrometerReadingEntity>,
        result: HydrometerResult
    ) {
        // 1. Save Locally
        hydrometerDao.saveCompleteTest(test, readings, result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = hydrometerDao.getHydrometerTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("HydrometerRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }
}
