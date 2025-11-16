package com.example.soillab.sieveanalysis.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface SieveRepository {
    val allReports: Flow<List<SieveAnalysisReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>>
    suspend fun getReportById(id: String): SieveAnalysisReport?
    suspend fun saveReport(report: SieveAnalysisReport)
    suspend fun deleteReport(reportId: String)
}

class SieveRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : SieveRepository {

    override val allReports: Flow<List<SieveAnalysisReport>> =
        reportDao.getAllSieveAnalysisReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>> =
        reportDao.getSieveAnalysisReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): SieveAnalysisReport? =
        reportDao.getSieveAnalysisReportById(id)

    override suspend fun saveReport(report: SieveAnalysisReport) =
        reportDao.insertSieveAnalysisReport(report)

    override suspend fun deleteReport(reportId: String) {
        reportDao.getSieveAnalysisReportById(reportId)?.let {
            reportDao.deleteSieveAnalysisReport(it)
        }
    }
}