package com.example.soillab.aggregate.repo

import com.example.soillab.aggregate.AggregateSgTest
import com.example.soillab.aggregate.AggregateSgTestWithDetails
import com.example.soillab.aggregate.UnitWeightTest
import com.example.soillab.aggregate.UnitWeightTestWithDetails
import com.example.soillab.data.AggregateReportDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

interface AggregatePropertiesRepository {
    // Aggregate SG
    val allSgTests: Flow<List<AggregateSgTestWithDetails>>
    fun getSgTestsForBorehole(boreholeId: String): Flow<List<AggregateSgTestWithDetails>>
    suspend fun getSgTestById(id: String): AggregateSgTestWithDetails?
    suspend fun saveSgTest(test: AggregateSgTest)
    suspend fun deleteSgTest(id: String)

    // Unit Weight
    val allUnitWeightTests: Flow<List<UnitWeightTestWithDetails>>
    fun getUnitWeightTestsForBorehole(boreholeId: String): Flow<List<UnitWeightTestWithDetails>>
    suspend fun getUnitWeightTestById(id: String): UnitWeightTestWithDetails?
    suspend fun saveUnitWeightTest(test: UnitWeightTest)
    suspend fun deleteUnitWeightTest(id: String)
}

class AggregatePropertiesRepositoryImpl @Inject constructor(
    private val reportDao: AggregateReportDao
) : AggregatePropertiesRepository {

    // --- Aggregate SG ---
    override val allSgTests: Flow<List<AggregateSgTestWithDetails>> =
        reportDao.getAllAggregateSgTestsWithDetails()

    override fun getSgTestsForBorehole(boreholeId: String): Flow<List<AggregateSgTestWithDetails>> =
        reportDao.getAggregateSgTestsForBorehole(boreholeId).map { list ->
            list.map { AggregateSgTestWithDetails(it) }
        }

    override suspend fun getSgTestById(id: String): AggregateSgTestWithDetails? =
        reportDao.getAggregateSgTestById(id)

    override suspend fun saveSgTest(test: AggregateSgTest) =
        reportDao.saveAggregateSgTest(test)

    override suspend fun deleteSgTest(id: String) {
        reportDao.getAggregateSgTestById(id)?.let {
            reportDao.deleteAggregateSgTest(it.test)
        }
    }

    // --- Unit Weight ---
    override val allUnitWeightTests: Flow<List<UnitWeightTestWithDetails>> =
        reportDao.getAllUnitWeightTestsWithDetails()

    override fun getUnitWeightTestsForBorehole(boreholeId: String): Flow<List<UnitWeightTestWithDetails>> =
        reportDao.getUnitWeightTestsForBorehole(boreholeId).map { list ->
            list.map { UnitWeightTestWithDetails(it) }
        }

    override suspend fun getUnitWeightTestById(id: String): UnitWeightTestWithDetails? =
        reportDao.getUnitWeightTestById(id)

    override suspend fun saveUnitWeightTest(test: UnitWeightTest) =
        reportDao.saveUnitWeightTest(test)

    override suspend fun deleteUnitWeightTest(id: String) {
        reportDao.getUnitWeightTestById(id)?.let {
            reportDao.deleteUnitWeightTest(it.test)
        }
    }
}