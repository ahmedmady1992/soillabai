package com.example.soillab.consolidation.repo

import com.example.soillab.consolidation.ConsolidationTestReport
import com.example.soillab.data.ReportDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface ConsolidationRepository {
    val allReports: Flow<List<ConsolidationTestReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<ConsolidationTestReport>>
    suspend fun getReportById(id: String): ConsolidationTestReport?
    suspend fun saveReport(report: ConsolidationTestReport)
    suspend fun deleteReport(id: String)
}

class ConsolidationRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : ConsolidationRepository {

    override val allReports: Flow<List<ConsolidationTestReport>> =
        reportDao.getAllConsolidationTestReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<ConsolidationTestReport>> =
        reportDao.getConsolidationTestReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): ConsolidationTestReport? =
        reportDao.getConsolidationTestReport(id)

    override suspend fun saveReport(report: ConsolidationTestReport) =
        reportDao.insertConsolidationTestReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getConsolidationTestReport(id)?.let {
            reportDao.deleteConsolidationTestReport(it)
        }
    }
}