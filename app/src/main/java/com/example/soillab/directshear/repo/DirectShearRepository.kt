package com.example.soillab.directshear.repo

import android.util.Log
import com.example.soillab.data.DirectShearDao
import com.example.soillab.directshear.*
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface DirectShearRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<DirectShearTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): DirectShearTestWithDetails?
    suspend fun saveTest(test: DirectShearTest, specimens: List<DirectShearSpecimenEntity>, result: DirectShearResult)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class DirectShearRepositoryImpl @Inject constructor(
    private val directShearDao: DirectShearDao,
    private val syncManager: FirestoreSyncManager
) : DirectShearRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<DirectShearTestWithDetails>> =
        directShearDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): DirectShearTestWithDetails? =
        directShearDao.getDirectShearTestWithDetails(id, userId)

    override suspend fun saveTest(test: DirectShearTest, specimens: List<DirectShearSpecimenEntity>, result: DirectShearResult) {
        // 1. Save Locally
        directShearDao.saveCompleteTest(test, specimens, result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = directShearDao.getDirectShearTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("DirectShearRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        directShearDao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("DirectShearRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
