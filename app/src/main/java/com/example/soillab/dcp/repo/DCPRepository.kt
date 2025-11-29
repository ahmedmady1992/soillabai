package com.example.soillab.dcp.repo

import com.example.soillab.data.DcpDao
import com.example.soillab.data.ReportDao
import com.example.soillab.dcp.DcpReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface DcpRepository {
    val allReports: Flow<List<DcpReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<DcpReport>>
    suspend fun getReportById(id: String): DcpReport?
    suspend fun saveReport(report: DcpReport)
    suspend fun deleteReport(id: String)
}

class DcpRepositoryImpl @Inject constructor(
    private val reportDao: DcpDao
) : DcpRepository {

    override val allReports: Flow<List<DcpReport>> =
        reportDao.getAllDcpReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<DcpReport>> =
        reportDao.getDcpReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): DcpReport? =
        reportDao.getDcpReportById(id)

    override suspend fun saveReport(report: DcpReport) =
        reportDao.insertDcpReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getDcpReportById(id)?.let {
            reportDao.deleteDcpReport(it)
        }
    }
}