package com.example.soillab.correction.repo

import com.example.soillab.correction.OversizeCorrectionReport
import com.example.soillab.data.OversizeCorrectionDao
import com.example.soillab.data.ReportDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface OversizeCorrectionRepository {
    val allReports: Flow<List<OversizeCorrectionReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>>
    suspend fun getReportById(id: String): OversizeCorrectionReport?
    suspend fun saveReport(report: OversizeCorrectionReport)
    suspend fun deleteReport(id: String)
}

class OversizeCorrectionRepositoryImpl @Inject constructor(
    private val reportDao: OversizeCorrectionDao
) : OversizeCorrectionRepository {

    override val allReports: Flow<List<OversizeCorrectionReport>> =
        reportDao.getAllOversizeCorrectionReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>> =
        reportDao.getOversizeCorrectionReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): OversizeCorrectionReport? =
        reportDao.getOversizeCorrectionReport(id)

    override suspend fun saveReport(report: OversizeCorrectionReport) =
        reportDao.insertOversizeCorrectionReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getOversizeCorrectionReport(id)?.let {
            reportDao.deleteOversizeCorrectionReport(it)
        }
    }
}