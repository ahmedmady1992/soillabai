package com.soilmaster.lab.consolidation.repo

import android.util.Log
import com.soilmaster.lab.consolidation.ConsolidationReadingEntity
import com.soilmaster.lab.consolidation.ConsolidationResult
import com.soilmaster.lab.consolidation.ConsolidationTest
import com.soilmaster.lab.consolidation.ConsolidationTestWithDetails
import com.soilmaster.lab.data.ConsolidationDao
import com.soilmaster.lab.sync.SupabaseSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConsolidationRepositoryImpl @Inject constructor(
    private val consolidationDao: ConsolidationDao,
    private val syncManager: SupabaseSyncManager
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
                    syncManager.syncDocument("test_reports", details)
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
                syncManager.deleteDocument("test_reports", "testId", id)
            } catch (e: Exception) {
                Log.w("ConsRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
