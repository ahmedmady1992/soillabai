package com.example.soillab.hydrometer.repo

import com.example.soillab.data.HydrometerDao
import com.example.soillab.data.ReportDao
import com.example.soillab.hydrometer.HydrometerReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface HydrometerRepository {
    val allReports: Flow<List<HydrometerReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<HydrometerReport>>
    suspend fun getReportById(id: String?): HydrometerReport?
    suspend fun saveReport(report: HydrometerReport)
    suspend fun deleteReport(reportId: String)
}

class HydrometerRepositoryImpl @Inject constructor(
    private val reportDao: HydrometerDao
) : HydrometerRepository {

    override val allReports: Flow<List<HydrometerReport>> =
        reportDao.getAllHydrometerReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<HydrometerReport>> =
        reportDao.getHydrometerReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String?): HydrometerReport? =
        reportDao.getHydrometerReportById(id)

    override suspend fun saveReport(report: HydrometerReport) =
        reportDao.insertHydrometerReport(report)

    override suspend fun deleteReport(reportId: String) {
        reportDao.getHydrometerReportById(reportId)?.let {
            reportDao.deleteHydrometerReport(it)
        }
    }
}