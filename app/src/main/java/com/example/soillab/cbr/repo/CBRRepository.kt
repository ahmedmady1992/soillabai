package com.example.soillab.cbr.repo

import com.example.soillab.cbr.CBRReport
import com.example.soillab.data.CbrDao
import com.example.soillab.data.ReportDao
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface CbrRepository {
    val allReports: Flow<List<CBRReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<CBRReport>>
    // 🟢 (تعديل) تم تغيير id من String? إلى String
    suspend fun getReportById(id: String): CBRReport?
    suspend fun saveReport(report: CBRReport)
    suspend fun deleteReport(reportId: String)
}

class CbrRepositoryImpl @Inject constructor(
    private val reportDao: CbrDao
) : CbrRepository {

    override val allReports: Flow<List<CBRReport>> =
        reportDao.getAllCbrReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<CBRReport>> =
        reportDao.getCBRReportsForBorehole(boreholeId)

    // 🟢 (تعديل) تم تغيير id من String? إلى String ليتوافق مع الـ DAO
    override suspend fun getReportById(id: String): CBRReport? =
        reportDao.getCbrReport(id)

    override suspend fun saveReport(report: CBRReport) =
        reportDao.insertCbrReport(report)

    override suspend fun deleteReport(reportId: String) {
        reportDao.getCbrReport(reportId)?.let {
            reportDao.deleteCbrReport(it)
        }
    }
}