package com.example.soillab.liquidlimittest.repo

import com.example.soillab.data.AtterbergDao
import com.example.soillab.data.ReportDao
import com.example.soillab.liquidlimittest.AtterbergReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

/**
 * Repository مسؤول فقط عن بيانات حدود أتربرج.
 * الموقع: داخل package الاختبار الخاص به (Feature-based packaging).
 */
interface AtterbergRepository {
    val allReports: Flow<List<AtterbergReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>>
    suspend fun getReportById(id: String): AtterbergReport?
    suspend fun saveReport(report: AtterbergReport)
    suspend fun deleteReport(reportId: String)
}

class AtterbergRepositoryImpl @Inject constructor(
    private val reportDao: AtterbergDao
) : AtterbergRepository {

    override val allReports: Flow<List<AtterbergReport>> =
        reportDao.getAllAtterbergReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>> =
        reportDao.getAtterbergReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): AtterbergReport? =
        reportDao.getAtterbergReport(id)

    override suspend fun saveReport(report: AtterbergReport) =
        reportDao.insertAtterbergReport(report)

    override suspend fun deleteReport(reportId: String) {
        reportDao.getAtterbergReport(reportId)?.let {
            reportDao.deleteAtterbergReport(it)
        }
    }
}