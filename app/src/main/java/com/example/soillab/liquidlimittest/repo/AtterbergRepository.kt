package com.example.soillab.liquidlimittest.repo

import android.util.Log
import com.example.soillab.data.AtterbergDao
import com.example.soillab.liquidlimittest.AtterbergResult
import com.example.soillab.liquidlimittest.AtterbergTest
import com.example.soillab.liquidlimittest.AtterbergTestWithDetails
import com.example.soillab.liquidlimittest.LiquidLimitSampleEntity
import com.example.soillab.liquidlimittest.PlasticLimitSampleEntity
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Repository مسؤول فقط عن بيانات حدود أتربرج.
 * الموقع: داخل package الاختبار الخاص به (Feature-based packaging).
 */
interface AtterbergRepository {
    fun getAllAtterbergTestsWithDetails(userId: String): Flow<List<AtterbergTestWithDetails>>
    fun getAtterbergTestsForBorehole(boreholeId: String, userId: String): Flow<List<AtterbergTestWithDetails>>
    suspend fun getAtterbergTestById(id: String, userId: String): AtterbergTestWithDetails?
    suspend fun saveCompleteAtterbergTest(test: AtterbergTest, llSamples: List<LiquidLimitSampleEntity>, plSamples: List<PlasticLimitSampleEntity>, result: AtterbergResult)
    suspend fun deleteAtterbergTest(testId: String, userId: String)
}

@Singleton
class AtterbergRepositoryImpl @Inject constructor(
    private val atterbergDao: AtterbergDao,
    private val syncManager: FirestoreSyncManager
) : AtterbergRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getAllAtterbergTestsWithDetails(userId: String): Flow<List<AtterbergTestWithDetails>> =
        atterbergDao.getAllAtterbergTestsWithDetails(userId)

    override fun getAtterbergTestsForBorehole(boreholeId: String, userId: String): Flow<List<AtterbergTestWithDetails>> =
        atterbergDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getAtterbergTestById(id: String, userId: String): AtterbergTestWithDetails? =
        atterbergDao.getAtterbergTestById(id, userId)

    override suspend fun saveCompleteAtterbergTest(test: AtterbergTest, llSamples: List<LiquidLimitSampleEntity>, plSamples: List<PlasticLimitSampleEntity>, result: AtterbergResult) {
        // 1. Save Locally
        atterbergDao.saveCompleteTest(test, llSamples, plSamples, result)
        
        // 2. Sync to Cloud (Background)
        repositoryScope.launch {
            try {
                val details = atterbergDao.getAtterbergTestById(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("AtterbergRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteAtterbergTest(testId: String, userId: String) {
        // 1. Delete Locally
        atterbergDao.deleteTestById(testId, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, testId)
            } catch (e: Exception) {
                Log.w("AtterbergRepo", "Cloud delete failed for test: $testId", e)
            }
        }
    }
}