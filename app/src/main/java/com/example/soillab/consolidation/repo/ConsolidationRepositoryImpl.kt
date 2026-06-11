package com.example.soillab.consolidation.repo

import android.util.Log
import com.example.soillab.consolidation.ConsolidationReadingEntity
import com.example.soillab.consolidation.ConsolidationResult
import com.example.soillab.consolidation.ConsolidationTest
import com.example.soillab.consolidation.ConsolidationTestWithDetails
import com.example.soillab.data.ConsolidationDao
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConsolidationRepositoryImpl @Inject constructor(
    private val consolidationDao: ConsolidationDao,
    private val syncManager: FirestoreSyncManager
) : ConsolidationRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ConsolidationTestWithDetails>> =
        consolidationDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): ConsolidationTestWithDetails? =
        consolidationDao.getConsolidationTestWithDetails(id, userId)

    override suspend fun saveTest(test: ConsolidationTest, readings: List<ConsolidationReadingEntity>, result: ConsolidationResult) {
        // 1. Save Locally
        consolidationDao.saveCompleteTest(test, readings, result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = consolidationDao.getConsolidationTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("ConsRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        consolidationDao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("ConsRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
