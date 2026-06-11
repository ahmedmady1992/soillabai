package com.example.soillab.aggregate.repo

import android.util.Log
import com.example.soillab.aggregate.AggregateSgTest
import com.example.soillab.aggregate.AggregateSgTestWithDetails
import com.example.soillab.aggregate.UnitWeightTest
import com.example.soillab.aggregate.UnitWeightTestWithDetails
import com.example.soillab.data.AggregateReportDao
import com.example.soillab.sync.SupabaseSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface AggregatePropertiesRepository {
    // Aggregate SG
    fun getAllSgTests(userId: String): Flow<List<AggregateSgTestWithDetails>>
    fun getSgTestsForBorehole(boreholeId: String, userId: String): Flow<List<AggregateSgTestWithDetails>>
    suspend fun getSgTestById(id: String, userId: String): AggregateSgTestWithDetails?
    suspend fun saveSgTest(test: AggregateSgTest)
    suspend fun deleteSgTest(id: String, userId: String)

    // Unit Weight
    fun getAllUnitWeightTests(userId: String): Flow<List<UnitWeightTestWithDetails>>
    fun getUnitWeightTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnitWeightTestWithDetails>>
    suspend fun getUnitWeightTestById(id: String, userId: String): UnitWeightTestWithDetails?
    suspend fun saveUnitWeightTest(test: UnitWeightTest)
    suspend fun deleteUnitWeightTest(id: String, userId: String)
}

@Singleton
class AggregatePropertiesRepositoryImpl @Inject constructor(
    private val reportDao: AggregateReportDao,
    private val syncManager: SupabaseSyncManager
) : AggregatePropertiesRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    // --- Aggregate SG ---
    override fun getAllSgTests(userId: String): Flow<List<AggregateSgTestWithDetails>> =
        reportDao.getAllAggregateSgTestsWithDetails(userId)

    override fun getSgTestsForBorehole(boreholeId: String, userId: String): Flow<List<AggregateSgTestWithDetails>> =
        reportDao.getAggregateSgTestsForBorehole(boreholeId, userId).map { list ->
            list.map { AggregateSgTestWithDetails(it) }
        }

    override suspend fun getSgTestById(id: String, userId: String): AggregateSgTestWithDetails? =
        reportDao.getAggregateSgTestById(id, userId)

    override suspend fun saveSgTest(test: AggregateSgTest) {
        // 1. Save Locally
        reportDao.saveAggregateSgTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = reportDao.getAggregateSgTestById(test.testId, test.userId)
                if (details != null) {
                    syncManager.syncDocument("test_reports", details)
                }
            } catch (e: Exception) {
                Log.w("AggPropRepo", "Sg sync failed: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteSgTest(id: String, userId: String) {
        reportDao.getAggregateSgTestById(id, userId)?.let {
            reportDao.deleteAggregateSgTest(it.test)
            repositoryScope.launch {
                syncManager.deleteDocument("test_reports", "testId", id)
            }
        }
    }

    // --- Unit Weight ---
    override fun getAllUnitWeightTests(userId: String): Flow<List<UnitWeightTestWithDetails>> =
        reportDao.getAllUnitWeightTestsWithDetails(userId)

    override fun getUnitWeightTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnitWeightTestWithDetails>> =
        reportDao.getUnitWeightTestsForBorehole(boreholeId, userId).map { list ->
            list.map { UnitWeightTestWithDetails(it) }
        }

    override suspend fun getUnitWeightTestById(id: String, userId: String): UnitWeightTestWithDetails? =
        reportDao.getUnitWeightTestById(id, userId)

    override suspend fun saveUnitWeightTest(test: UnitWeightTest) {
        // 1. Save Locally
        reportDao.saveUnitWeightTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = reportDao.getUnitWeightTestById(test.testId, test.userId)
                if (details != null) {
                    syncManager.syncDocument("test_reports", details)
                }
            } catch (e: Exception) {
                Log.w("AggPropRepo", "Unit Weight sync failed: ${test.testId}", e)
            }
        }
    }

    override suspend fun deleteUnitWeightTest(id: String, userId: String) {
        reportDao.getUnitWeightTestById(id, userId)?.let {
            reportDao.deleteUnitWeightTest(it.test)
            repositoryScope.launch {
                syncManager.deleteDocument("test_reports", "testId", id)
            }
        }
    }
}