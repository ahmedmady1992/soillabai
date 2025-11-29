package com.example.soillab.aggregate.repo

import com.example.soillab.aggregate.AggregateSgTest
import com.example.soillab.data.UnitWeightCore
import com.example.soillab.data.AggregateReportDao
import com.example.soillab.data.UnitWeightDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

interface AggregateUnitWeightRepository {
    // Aggregate SG
    fun getAggregateSgTestsForBorehole(boreholeId: String): Flow<List<AggregateSgTest>>
    suspend fun getAggregateSgTest(id: String): AggregateSgTest?
    suspend fun saveAggregateSgTest(test: AggregateSgTest)
    suspend fun deleteAggregateSgTest(id: String)

    // Unit Weight
    fun getUnitWeightTestsForBorehole(boreholeId: String): Flow<List<UnitWeightCore>>
    suspend fun getUnitWeightTest(id: String): UnitWeightCore?
    suspend fun saveUnitWeightTest(test: UnitWeightCore)
    suspend fun deleteUnitWeightTest(id: String)
}

@Singleton
class AggregateUnitWeightRepositoryImpl @Inject constructor(
    private val dao: AggregateReportDao,
    private val unitWeightDao: UnitWeightDao
) : AggregateUnitWeightRepository {

    // Aggregate SG
    override fun getAggregateSgTestsForBorehole(boreholeId: String) = dao.getAggregateSgTestsForBorehole(boreholeId)
    override suspend fun getAggregateSgTest(id: String) = dao.getAggregateSgTest(id)
    override suspend fun saveAggregateSgTest(test: AggregateSgTest) = dao.saveAggregateSgTest(test)
    override suspend fun deleteAggregateSgTest(id: String) = dao.deleteAggregateSgTestById(id)

    // Unit Weight
    override fun getUnitWeightTestsForBorehole(boreholeId: String) = unitWeightDao.getUnitWeightTestsForBorehole(boreholeId)
    override suspend fun getUnitWeightTest(id: String) = unitWeightDao.getUnitWeightTest(id)
    override suspend fun saveUnitWeightTest(test: UnitWeightCore) = unitWeightDao.saveUnitWeightTest(test)
    override suspend fun deleteUnitWeightTest(id: String) = unitWeightDao.deleteTestById(id)
}
