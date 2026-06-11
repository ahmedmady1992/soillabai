package com.example.soillab.correction.repo

import android.util.Log
import com.example.soillab.correction.OversizeCorrectionTest
import com.example.soillab.correction.OversizeCorrectionTestWithDetails
import com.example.soillab.data.OversizeCorrectionDao
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface OversizeCorrectionRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<OversizeCorrectionTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): OversizeCorrectionTestWithDetails?
    suspend fun saveTest(test: OversizeCorrectionTest)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class OversizeCorrectionRepositoryImpl @Inject constructor(
    private val dao: OversizeCorrectionDao,
    private val syncManager: FirestoreSyncManager
) : OversizeCorrectionRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<OversizeCorrectionTestWithDetails>> =
        dao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): OversizeCorrectionTestWithDetails? =
        dao.getOversizeCorrectionTestById(id, userId)

    override suspend fun saveTest(test: OversizeCorrectionTest) {
        // 1. Save Locally
        dao.saveTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = dao.getOversizeCorrectionTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("OversizeRepo", "Cloud sync failed for test: ${test.testId}", e)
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
                Log.w("OversizeRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
