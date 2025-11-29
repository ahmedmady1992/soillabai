package com.example.soillab.sieveanalysis.repo

import com.example.soillab.data.ReportDao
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
}

/**
 * التنفيذ الفعلي للمستودع.
 * تم تصحيح استدعاءات DAO لتتوافق مع الأسماء الطويلة (getSieveAnalysisReports...).
 */
@Singleton
class SieveRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : SieveRepository {

    override fun getReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>> {
        // ✅ تصحيح الاسم: استخدام getSieveAnalysisReportsForBorehole بدلاً من النسخة المختصرة
        return reportDao.getSieveAnalysisReportsForBorehole(boreholeId)
    }

    override suspend fun getReportById(id: String): SieveAnalysisReport? {
        // ✅ تصحيح الاسم
        return reportDao.getSieveAnalysisReportById(id)
    }

    override suspend fun saveReport(report: SieveAnalysisReport) {
        // ✅ تصحيح الاسم
        reportDao.insertSieveAnalysisReport(report)
    }

    override suspend fun deleteReport(reportId: String) {
        val report = reportDao.getSieveAnalysisReportById(reportId)
        if (report != null) {
            // ✅ تصحيح الاسم
            reportDao.deleteSieveAnalysisReport(report)
        }
    }
}