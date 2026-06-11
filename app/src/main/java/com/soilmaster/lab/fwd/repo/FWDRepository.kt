package com.soilmaster.lab.fwd.repo

import android.util.Log
import com.soilmaster.lab.data.FwdDao
import com.soilmaster.lab.fwd.FwdResult
import com.soilmaster.lab.fwd.FwdSensorReadingEntity
import com.soilmaster.lab.fwd.FwdTest
import com.soilmaster.lab.fwd.FwdTestWithDetails
import com.soilmaster.lab.sync.SupabaseSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface FwdRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<FwdTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): FwdTestWithDetails?
    suspend fun saveTest(test: FwdTest, readings: List<FwdSensorReadingEntity>, result: FwdResult)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class FwdRepositoryImpl @Inject constructor(
    private val fwdDao: FwdDao,
    private val syncManager: SupabaseSyncManager
) : FwdRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<FwdTestWithDetails>> =
        fwdDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): FwdTestWithDetails? =
        fwdDao.getFwdTestWithDetails(id, userId)

    override suspend fun saveTest(test: FwdTest, readings: List<FwdSensorReadingEntity>, result: FwdResult) {
        // 1. Save Locally
        fwdDao.saveCompleteTest(test, readings, result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = fwdDao.getFwdTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    syncManager.syncDocument("test_reports", details)
                }
            } catch (e: Exception) {
                Log.w("FwdRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        fwdDao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                syncManager.deleteDocument("test_reports", "testId", id)
            } catch (e: Exception) {
                Log.w("FwdRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
