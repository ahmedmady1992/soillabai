package com.example.soillab.permeability.repo

import com.example.soillab.data.PermeabilityDao
import com.example.soillab.data.ReportDao
import com.example.soillab.permeability.PermeabilityReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface PermeabilityRepository {
    val allReports: Flow<List<PermeabilityReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<PermeabilityReport>>
    suspend fun getReportById(id: String): PermeabilityReport?
    suspend fun saveReport(report: PermeabilityReport)
    suspend fun deleteReport(id: String)
}

class PermeabilityRepositoryImpl @Inject constructor(
    private val reportDao: PermeabilityDao
) : PermeabilityRepository {

    override val allReports: Flow<List<PermeabilityReport>> =
        reportDao.getAllPermeabilityReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<PermeabilityReport>> =
        reportDao.getPermeabilityReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): PermeabilityReport? =
        reportDao.getPermeabilityReportById(id)

    override suspend fun saveReport(report: PermeabilityReport) =
        reportDao.insertPermeabilityReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getPermeabilityReportById(id)?.let {
            reportDao.deletePermeabilityReport(it)
        }
    }
}