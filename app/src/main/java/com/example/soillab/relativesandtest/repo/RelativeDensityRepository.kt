package com.example.soillab.relativesandtest.repo

import com.example.soillab.data.RelativeDensityDao
import com.example.soillab.relativesandtest.RelativeDensityReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface RelativeDensityRepository {
    fun getReportsForBorehole(boreholeId: String): Flow<List<RelativeDensityReport>>
    fun getAllReports(): Flow<List<RelativeDensityReport>>
    suspend fun getReportById(id: String): RelativeDensityReport?
    suspend fun saveReport(report: RelativeDensityReport)
    suspend fun deleteReport(id: String)
}

class RelativeDensityRepositoryImpl @Inject constructor(
    private val dao: RelativeDensityDao
) : RelativeDensityRepository {
    override fun getReportsForBorehole(boreholeId: String): Flow<List<RelativeDensityReport>> =
        dao.getReportsForBorehole(boreholeId)

    override fun getAllReports(): Flow<List<RelativeDensityReport>> =
        dao.getAllReports()

    override suspend fun getReportById(id: String): RelativeDensityReport? =
        dao.getReportById(id)

    override suspend fun saveReport(report: RelativeDensityReport) =
        dao.insertReport(report)

    override suspend fun deleteReport(id: String) =
        dao.deleteReportById(id)
}
