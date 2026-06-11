package com.example.soillab.relativesandtest.repo

import android.util.Log
import com.example.soillab.data.RelativeDensityDao
import com.example.soillab.relativesandtest.RelativeDensityTest
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface RelativeDensityRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<RelativeDensityTest>>
    suspend fun getTestById(id: String, userId: String): RelativeDensityTest?
    suspend fun saveTest(test: RelativeDensityTest)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class RelativeDensityRepositoryImpl @Inject constructor(
    private val dao: RelativeDensityDao,
    private val syncManager: FirestoreSyncManager
) : RelativeDensityRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<RelativeDensityTest>> =
        dao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): RelativeDensityTest? =
        dao.getRelativeDensityTest(id, userId)

    override suspend fun saveTest(test: RelativeDensityTest) {
        // 1. Save Locally
        dao.saveTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = dao.getRelativeDensityTest(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("RelativeDensityRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        dao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("RelativeDensityRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
