package com.example.soillab.unconfined.repo

import android.util.Log
import com.example.soillab.data.UnconfinedDao
import com.example.soillab.sync.FirestoreSyncManager
import com.example.soillab.unconfined.UnconfinedTest
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface UnconfinedRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnconfinedTest>>
    suspend fun getTestById(id: String, userId: String): UnconfinedTest?
    suspend fun saveTest(test: UnconfinedTest)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class UnconfinedRepositoryImpl @Inject constructor(
    private val unconfinedDao: UnconfinedDao,
    private val syncManager: FirestoreSyncManager
) : UnconfinedRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnconfinedTest>> =
        unconfinedDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): UnconfinedTest? =
        unconfinedDao.getUnconfinedTest(id, userId)

    override suspend fun saveTest(test: UnconfinedTest) {
        // 1. Save Locally
        unconfinedDao.saveTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = unconfinedDao.getUnconfinedTest(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("UnconfinedRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        unconfinedDao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("UnconfinedRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
