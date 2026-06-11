package com.example.soillab.specificgravity.repo

import android.util.Log
import com.example.soillab.data.SpecificGravityDao
import com.example.soillab.specificgravity.GsTrialEntity
import com.example.soillab.specificgravity.SpecificGravityTest
import com.example.soillab.specificgravity.SpecificGravityTestWithDetails
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface SpecificGravityRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SpecificGravityTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): SpecificGravityTestWithDetails?
    suspend fun saveTest(test: SpecificGravityTest, trials: List<GsTrialEntity>)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class SpecificGravityRepositoryImpl @Inject constructor(
    private val specificGravityDao: SpecificGravityDao,
    private val syncManager: FirestoreSyncManager
) : SpecificGravityRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SpecificGravityTestWithDetails>> =
        specificGravityDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): SpecificGravityTestWithDetails? =
        specificGravityDao.getSpecificGravityTest(id, userId)

    override suspend fun saveTest(test: SpecificGravityTest, trials: List<GsTrialEntity>) {
        // 1. Save Locally
        specificGravityDao.saveCompleteTest(test, trials)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = specificGravityDao.getSpecificGravityTest(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("GsRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        specificGravityDao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("GsRepo", "Cloud delete failed for test: $id", e)
            }
        }
    }
}
