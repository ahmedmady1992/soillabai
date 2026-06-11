package com.example.soillab.permeability.repo

import android.util.Log
import com.example.soillab.data.PermeabilityDao
import com.example.soillab.permeability.PermeabilityTest
import com.example.soillab.permeability.PermeabilityTestWithDetails
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface PermeabilityRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<PermeabilityTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): PermeabilityTestWithDetails?
    suspend fun saveTest(test: PermeabilityTest)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class PermeabilityRepositoryImpl @Inject constructor(
    private val permeabilityDao: PermeabilityDao,
    private val syncManager: FirestoreSyncManager
) : PermeabilityRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<PermeabilityTestWithDetails>> =
        permeabilityDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): PermeabilityTestWithDetails? =
        permeabilityDao.getPermeabilityTestById(id, userId)

    override suspend fun saveTest(test: PermeabilityTest) {
        // 1. Save Locally
        permeabilityDao.insertTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = permeabilityDao.getPermeabilityTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("PermRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        permeabilityDao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("PermRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
