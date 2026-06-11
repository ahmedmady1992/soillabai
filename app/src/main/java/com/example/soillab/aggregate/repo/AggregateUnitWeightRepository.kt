package com.example.soillab.aggregate.repo

import android.util.Log
import com.example.soillab.aggregate.AggregateSgTest
import com.example.soillab.data.UnitWeightCore
import com.example.soillab.data.AggregateReportDao
import com.example.soillab.data.UnitWeightDao
import com.example.soillab.sync.FirestoreSyncManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface AggregateUnitWeightRepository {
    // Aggregate SG
    fun getAggregateSgTestsForBorehole(boreholeId: String, userId: String): Flow<List<AggregateSgTest>>
    suspend fun getAggregateSgTest(id: String, userId: String): AggregateSgTest?
    suspend fun saveAggregateSgTest(test: AggregateSgTest)
    suspend fun deleteAggregateSgTest(id: String, userId: String)

    // Unit Weight
    fun getUnitWeightTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnitWeightCore>>
    suspend fun getUnitWeightTest(id: String, userId: String): UnitWeightCore?
    suspend fun saveUnitWeightTest(test: UnitWeightCore)
    suspend fun deleteUnitWeightTest(id: String, userId: String)
}

@Singleton
class AggregateUnitWeightRepositoryImpl @Inject constructor(
    private val dao: AggregateReportDao,
    private val unitWeightDao: UnitWeightDao,
    private val syncManager: FirestoreSyncManager
) : AggregateUnitWeightRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    // Aggregate SG
    override fun getAggregateSgTestsForBorehole(boreholeId: String, userId: String) = dao.getAggregateSgTestsForBorehole(boreholeId, userId)
    override suspend fun getAggregateSgTest(id: String, userId: String) = dao.getAggregateSgTest(id, userId)
    override suspend fun saveAggregateSgTest(test: AggregateSgTest) {
        // 1. Save Locally
        dao.saveAggregateSgTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = dao.getAggregateSgTest(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("AggUnitRepo", "Sg sync failed: ${test.testId}", e)
            }
        }
    }
    override suspend fun deleteAggregateSgTest(id: String, userId: String) {
        dao.deleteAggregateSgTestById(id, userId)
        repositoryScope.launch {
            syncManager.deleteDocument("users/$userId/reports", id)
        }
    }

    // Unit Weight
    override fun getUnitWeightTestsForBorehole(boreholeId: String, userId: String) = unitWeightDao.getUnitWeightTestsForBorehole(boreholeId, userId)
    override suspend fun getUnitWeightTest(id: String, userId: String) = unitWeightDao.getUnitWeightTest(id, userId)
    override suspend fun saveUnitWeightTest(test: UnitWeightCore) {
        // 1. Save Locally
        unitWeightDao.saveUnitWeightTest(test)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = unitWeightDao.getUnitWeightTest(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("AggUnitRepo", "Unit weight sync failed: ${test.testId}", e)
            }
        }
    }
    override suspend fun deleteUnitWeightTest(id: String, userId: String) {
        unitWeightDao.deleteTestById(id, userId)
        repositoryScope.launch {
            syncManager.deleteDocument("users/$userId/reports", id)
        }
    }
}
