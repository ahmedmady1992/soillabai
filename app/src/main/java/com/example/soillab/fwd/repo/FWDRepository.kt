package com.example.soillab.fwd.repo

import android.util.Log
import com.example.soillab.data.FwdDao
import com.example.soillab.fwd.FwdResult
import com.example.soillab.fwd.FwdSensorReadingEntity
import com.example.soillab.fwd.FwdTest
import com.example.soillab.fwd.FwdTestWithDetails
import com.example.soillab.sync.FirestoreSyncManager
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
    private val syncManager: FirestoreSyncManager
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
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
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
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("FwdRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
