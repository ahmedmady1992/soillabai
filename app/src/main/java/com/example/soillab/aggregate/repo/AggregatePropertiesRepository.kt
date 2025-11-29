package com.example.soillab.aggregate.repo

import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.data.AggregateReportDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface AggregatePropertiesRepository {
    // Aggregate SG
    val allSgReports: Flow<List<AggregateSgReport>>
    fun getSgReportsForBorehole(boreholeId: String): Flow<List<AggregateSgReport>>
    suspend fun getSgReportById(id: String): AggregateSgReport?
    suspend fun saveSgReport(report: AggregateSgReport)
    suspend fun deleteSgReport(id: String)

    // Unit Weight
    val allUnitWeightReports: Flow<List<UnitWeightReport>>
    fun getUnitWeightReportsForBorehole(boreholeId: String): Flow<List<UnitWeightReport>>
    suspend fun getUnitWeightReportById(id: String): UnitWeightReport?
    suspend fun saveUnitWeightReport(report: UnitWeightReport)
    suspend fun deleteUnitWeightReport(id: String)
}

class AggregatePropertiesRepositoryImpl @Inject constructor(
    private val reportDao: AggregateReportDao
) : AggregatePropertiesRepository {

    // --- Aggregate SG ---
    override val allSgReports: Flow<List<AggregateSgReport>> =
        reportDao.getAllAggregateSgReports()

    override fun getSgReportsForBorehole(boreholeId: String): Flow<List<AggregateSgReport>> =
        reportDao.getAggregateSgReportsForBorehole(boreholeId)

    override suspend fun getSgReportById(id: String): AggregateSgReport? =
        reportDao.getAggregateSgReportById(id)

    override suspend fun saveSgReport(report: AggregateSgReport) =
        reportDao.insertAggregateSgReport(report)

    override suspend fun deleteSgReport(id: String) {
        reportDao.getAggregateSgReportById(id)?.let {
            reportDao.deleteAggregateSgReport(it)
        }
    }

    // --- Unit Weight ---
    override val allUnitWeightReports: Flow<List<UnitWeightReport>> =
        reportDao.getAllUnitWeightReports()

    override fun getUnitWeightReportsForBorehole(boreholeId: String): Flow<List<UnitWeightReport>> =
        reportDao.getUnitWeightReportsForBorehole(boreholeId)

    override suspend fun getUnitWeightReportById(id: String): UnitWeightReport? =
        reportDao.getUnitWeightReportById(id)

    override suspend fun saveUnitWeightReport(report: UnitWeightReport) =
        reportDao.insertUnitWeightReport(report)

    override suspend fun deleteUnitWeightReport(id: String) {
        reportDao.getUnitWeightReportById(id)?.let {
            reportDao.deleteUnitWeightReport(it)
        }
    }
}