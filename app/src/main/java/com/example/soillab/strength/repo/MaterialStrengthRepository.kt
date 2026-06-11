package com.example.soillab.strength.repo

import android.util.Log
import com.example.soillab.data.MaterialStrengthDao
import com.example.soillab.strength.MaterialStrengthTest
import com.example.soillab.strength.MaterialStrengthTestWithDetails
import com.example.soillab.sync.SupabaseSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface MaterialStrengthRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<MaterialStrengthTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): MaterialStrengthTestWithDetails?
    suspend fun saveTest(test: MaterialStrengthTest)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class MaterialStrengthRepositoryImpl @Inject constructor(
    private val dao: MaterialStrengthDao,
    private val syncManager: SupabaseSyncManager
) : MaterialStrengthRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<MaterialStrengthTestWithDetails>> =
        dao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): MaterialStrengthTestWithDetails? =
        dao.getMaterialStrengthTestWithDetails(id, userId)

    override suspend fun saveTest(test: MaterialStrengthTest) {
        // 1. Save Locally
        dao.insertTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = dao.getMaterialStrengthTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    syncManager.syncDocument("test_reports", details)
                }
            } catch (e: Exception) {
                Log.w("StrengthRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        dao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                syncManager.deleteDocument("test_reports", "testId", id)
            } catch (e: Exception) {
                Log.w("StrengthRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
