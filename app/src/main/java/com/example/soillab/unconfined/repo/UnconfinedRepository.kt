package com.example.soillab.unconfined.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.data.UnconfinedDao
import com.example.soillab.unconfined.UnconfinedTestReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface UnconfinedRepository {
    val allReports: Flow<List<UnconfinedTestReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<UnconfinedTestReport>>
    suspend fun getReportById(id: String): UnconfinedTestReport?
    suspend fun saveReport(report: UnconfinedTestReport)
    suspend fun deleteReport(id: String)
}

class UnconfinedRepositoryImpl @Inject constructor(
    private val reportDao: UnconfinedDao
) : UnconfinedRepository {

    override val allReports: Flow<List<UnconfinedTestReport>> =
        reportDao.getAllUnconfinedTestReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<UnconfinedTestReport>> =
        reportDao.getUnconfinedTestReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): UnconfinedTestReport? =
        reportDao.getUnconfinedTestReport(id) // تأكدنا أن هذا الاسم يطابق DAO

    override suspend fun saveReport(report: UnconfinedTestReport) =
        reportDao.insertUnconfinedTestReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getUnconfinedTestReport(id)?.let {
            reportDao.deleteUnconfinedTestReport(it)
        }
    }
}