package com.example.soillab.resilientmodulus.repo

import android.util.Log
import com.example.soillab.data.ResilientModulusDao
import com.example.soillab.resilientmodulus.*
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface ResilientModulusRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ResilientModulusTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): ResilientModulusTestWithDetails?
    suspend fun saveTest(test: ResilientModulusTest, points: List<ModulusTestPointEntity>, result: ResilientModulusResult)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class ResilientModulusRepositoryImpl @Inject constructor(
    private val dao: ResilientModulusDao,
    private val syncManager: FirestoreSyncManager
) : ResilientModulusRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ResilientModulusTestWithDetails>> =
        dao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): ResilientModulusTestWithDetails? =
        dao.getResilientModulusTestWithDetails(id, userId)

    override suspend fun saveTest(test: ResilientModulusTest, points: List<ModulusTestPointEntity>, result: ResilientModulusResult) {
        // 1. Save Locally
        dao.saveCompleteTest(test, points, result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = dao.getResilientModulusTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("ModulusRepo", "Cloud sync failed for test: ${test.testId}", e)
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
                Log.w("ModulusRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
