package com.example.soillab.dcp.repo

import android.util.Log
import com.example.soillab.data.DcpDao
import com.example.soillab.dcp.*
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface DcpRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<DcpTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): DcpTestWithDetails?
    suspend fun saveTest(test: DcpTest, readings: List<DcpReadingEntity>, result: DcpResult)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class DcpRepositoryImpl @Inject constructor(
    private val dcpDao: DcpDao,
    private val syncManager: FirestoreSyncManager
) : DcpRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<DcpTestWithDetails>> =
        dcpDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): DcpTestWithDetails? =
        dcpDao.getDcpTestWithDetails(id, userId)

    override suspend fun saveTest(test: DcpTest, readings: List<DcpReadingEntity>, result: DcpResult) {
        // 1. Save Locally
        dcpDao.saveCompleteTest(test, readings, result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = dcpDao.getDcpTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("DcpRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        dcpDao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("DcpRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
