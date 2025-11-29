package com.example.soillab.fielddensity.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.data.SandConeDao
import com.example.soillab.fielddensity.SandConeReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface SandConeRepository {
    val allReports: Flow<List<SandConeReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>>
    suspend fun getReportById(id: String?): SandConeReport?
    suspend fun saveReport(report: SandConeReport)
    suspend fun deleteReport(reportId: String)
}

class SandConeRepositoryImpl @Inject constructor(
    private val reportDao: SandConeDao
) : SandConeRepository {

    override val allReports: Flow<List<SandConeReport>> =
        reportDao.getAllSandConeReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>> =
        reportDao.getSandConeReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String?): SandConeReport? =
        reportDao.getSandConeReport(id)

    override suspend fun saveReport(report: SandConeReport) =
        reportDao.insertSandConeReport(report)

    override suspend fun deleteReport(reportId: String) {
        reportDao.getSandConeReport(reportId)?.let {
            reportDao.deleteSandConeReport(it)
        }
    }
}