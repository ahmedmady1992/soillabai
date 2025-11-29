package com.example.soillab.sieveanalysis.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.data.SieveDao
import com.example.soillab.data.Specification
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * واجهة المستودع (Repository Interface).
 */
interface SieveRepository {
    fun getReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>>
    suspend fun getReportById(id: String): SieveAnalysisReport?
    suspend fun saveReport(report: SieveAnalysisReport)
    suspend fun deleteReport(reportId: String)
    
    // Specifications
    fun getAllCustomSpecs(): Flow<List<Specification>>
    suspend fun saveCustomSpec(spec: Specification)
    suspend fun deleteCustomSpec(spec: Specification)
}

/**
 * التنفيذ الفعلي للمستودع.
 * تم تصحيح استدعاءات DAO لتتوافق مع الأسماء الطويلة (getSieveAnalysisReports...).
 */
@Singleton
class SieveRepositoryImpl @Inject constructor(
    private val sieveDao: SieveDao,
    private val reportDao: ReportDao // Inject the general ReportDao for CustomSpecs
) : SieveRepository {

    override fun getReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>> {
        return sieveDao.getSieveAnalysisReportsForBorehole(boreholeId)
    }

    override suspend fun getReportById(id: String): SieveAnalysisReport? {
        return sieveDao.getSieveAnalysisReportById(id)
    }

    override suspend fun saveReport(report: SieveAnalysisReport) {
        sieveDao.insertSieveAnalysisReport(report)
    }

    override suspend fun deleteReport(reportId: String) {
        val report = sieveDao.getSieveAnalysisReportById(reportId)
        if (report != null) {
            sieveDao.deleteSieveAnalysisReport(report)
        }
    }

    override fun getAllCustomSpecs(): Flow<List<Specification>> {
        return reportDao.getAllCustomSpecs()
    }

    override suspend fun saveCustomSpec(spec: Specification) {
        reportDao.insertCustomSpec(spec)
    }

    override suspend fun deleteCustomSpec(spec: Specification) {
        reportDao.deleteCustomSpec(spec)
    }
}