package com.example.soillab.fielddensity.repo

import android.util.Log
import com.example.soillab.data.SandConeDao
import com.example.soillab.fielddensity.SandConeTest
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface SandConeRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SandConeTest>>
    suspend fun getTestById(id: String, userId: String): SandConeTest?
    suspend fun saveTest(test: SandConeTest)
    suspend fun deleteTest(testId: String, userId: String)
}

@Singleton
class SandConeRepositoryImpl @Inject constructor(
    private val sandConeDao: SandConeDao,
    private val syncManager: FirestoreSyncManager
) : SandConeRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SandConeTest>> =
        sandConeDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): SandConeTest? =
        sandConeDao.getSandConeTest(id, userId)

    override suspend fun saveTest(test: SandConeTest) {
        // 1. Save Locally
        sandConeDao.saveTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = sandConeDao.getSandConeTest(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("SandConeRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(testId: String, userId: String) {
        // 1. Delete Locally
        sandConeDao.deleteTestById(testId, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, testId)
            } catch (e: Exception) {
                Log.w("SandConeRepo", "Cloud delete failed for test: $testId", e)
            }
        }
    }
}
