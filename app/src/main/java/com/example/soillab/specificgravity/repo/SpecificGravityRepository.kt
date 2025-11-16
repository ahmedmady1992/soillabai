package com.example.soillab.specificgravity.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.specificgravity.SpecificGravityReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface SpecificGravityRepository {
    val allReports: Flow<List<SpecificGravityReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>>
    suspend fun getReportById(id: String): SpecificGravityReport?
    suspend fun saveReport(report: SpecificGravityReport)
    suspend fun deleteReport(reportId: String)
}

class SpecificGravityRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : SpecificGravityRepository {

    override val allReports: Flow<List<SpecificGravityReport>> =
        reportDao.getAllSpecificGravityReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>> =
        reportDao.getSpecificGravityReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): SpecificGravityReport? =
        reportDao.getSpecificGravityReport(id)

    override suspend fun saveReport(report: SpecificGravityReport) =
        reportDao.insertSpecificGravityReport(report)

    override suspend fun deleteReport(reportId: String) {
        reportDao.getSpecificGravityReport(reportId)?.let {
            reportDao.deleteSpecificGravityReport(it)
        }
    }
}