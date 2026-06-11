package com.example.soillab.proctor.repo

import android.util.Log
import com.example.soillab.data.ProctorDao
import com.example.soillab.proctor.ProctorTestWithDetails
import com.example.soillab.proctor.ProctorTest
import com.example.soillab.proctor.ProctorDataPointEntity
import com.example.soillab.proctor.ProctorResult
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface ProctorRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ProctorTestWithDetails>>
    fun getTestsForUser(userId: String): Flow<List<ProctorTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): ProctorTestWithDetails?
    suspend fun saveTest(test: ProctorTest, points: List<ProctorDataPointEntity>, result: ProctorResult)
    suspend fun deleteTest(testId: String, userId: String)
}

@Singleton
class ProctorRepositoryImpl @Inject constructor(
    private val proctorDao: ProctorDao,
    private val syncManager: FirestoreSyncManager
) : ProctorRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ProctorTestWithDetails>> =
        proctorDao.getTestsForBorehole(boreholeId, userId)

    override fun getTestsForUser(userId: String): Flow<List<ProctorTestWithDetails>> =
        proctorDao.getAllProctorTestsWithDetails(userId)

    override suspend fun getTestById(id: String, userId: String): ProctorTestWithDetails? =
        proctorDao.getProctorTestWithDetails(id, userId)

    override suspend fun saveTest(test: ProctorTest, points: List<ProctorDataPointEntity>, result: ProctorResult) {
        // 1. Save Locally
        proctorDao.saveCompleteTest(test, points, result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = proctorDao.getProctorTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("ProctorRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(testId: String, userId: String) {
        // 1. Delete Locally
        proctorDao.deleteTestById(testId, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, testId)
            } catch (e: Exception) {
                Log.w("ProctorRepo", "Cloud delete failed for test: $testId", e)
            }
        }
    }
}