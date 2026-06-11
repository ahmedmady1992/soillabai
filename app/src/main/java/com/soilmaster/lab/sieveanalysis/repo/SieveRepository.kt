package com.soilmaster.lab.sieveanalysis.repo

import android.util.Log
import com.soilmaster.lab.data.ReportDao
import com.soilmaster.lab.data.SieveDao
import com.soilmaster.lab.data.Specification
import com.soilmaster.lab.sieveanalysis.*
import com.soilmaster.lab.sync.SupabaseSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface SieveRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SieveTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): SieveTestWithDetails?
    suspend fun saveTest(test: SieveTest, sieves: List<SieveEntity>, result: SieveResult)
    suspend fun deleteTest(testId: String, userId: String)
    
    // Specifications can remain as they are, managed by a general ReportDao
    fun getAllCustomSpecs(userId: String): Flow<List<Specification>>
    fun getPredefinedSpecs(): Flow<List<Specification>>
    suspend fun saveCustomSpec(spec: Specification)
    suspend fun deleteCustomSpec(spec: Specification)
}

@Singleton
class SieveRepositoryImpl @Inject constructor(
    private val sieveDao: SieveDao,
    private val reportDao: ReportDao, // Inject the general ReportDao for CustomSpecs
    private val syncManager: SupabaseSyncManager
) : SieveRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SieveTestWithDetails>> {
        return sieveDao.getTestsForBorehole(boreholeId, userId)
    }

    override suspend fun getTestById(id: String, userId: String): SieveTestWithDetails? {
        return sieveDao.getSieveTestWithDetails(id, userId)
    }

    override suspend fun saveTest(test: SieveTest, sieves: List<SieveEntity>, result: SieveResult) {
        // 1. Save Locally
        sieveDao.saveCompleteTest(test, sieves, result)

        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = sieveDao.getSieveTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    syncManager.syncDocument("test_reports", details)
                }
            } catch (e: Exception) {
                Log.w("SieveRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteTest(testId: String, userId: String) {
        // 1. Delete Locally
        sieveDao.deleteTestById(testId, userId)

        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                syncManager.deleteDocument("test_reports", "testId", testId)
            } catch (e: Exception) {
                Log.w("SieveRepo", "Cloud delete failed for test: $testId", e)
            }
        }
    }

    override fun getAllCustomSpecs(userId: String): Flow<List<Specification>> {
        return reportDao.getAllCustomSpecs(userId)
    }

    override fun getPredefinedSpecs(): Flow<List<Specification>> {
        return flowOf(com.soilmaster.lab.data.SpecificationRepository.getPredefinedSpecs())
    }

    override suspend fun saveCustomSpec(spec: Specification) {
        reportDao.insertCustomSpec(spec)
    }

    override suspend fun deleteCustomSpec(spec: Specification) {
        reportDao.deleteCustomSpec(spec)
    }
}
