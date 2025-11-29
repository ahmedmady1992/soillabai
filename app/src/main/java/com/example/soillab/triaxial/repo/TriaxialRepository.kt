package com.example.soillab.triaxial.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.data.TriaxialDao
import com.example.soillab.triaxial.TriaxialTestReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface TriaxialRepository {
    val allReports: Flow<List<TriaxialTestReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<TriaxialTestReport>>
    suspend fun getReportById(id: String): TriaxialTestReport?
    suspend fun saveReport(report: TriaxialTestReport)
    suspend fun deleteReport(id: String)
}

class TriaxialRepositoryImpl @Inject constructor(
    private val reportDao: TriaxialDao
) : TriaxialRepository {

    override val allReports: Flow<List<TriaxialTestReport>> =
        reportDao.getAllTriaxialTestReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<TriaxialTestReport>> =
        reportDao.getTriaxialTestReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): TriaxialTestReport? =
        reportDao.getTriaxialTestReport(id)

    override suspend fun saveReport(report: TriaxialTestReport) =
        reportDao.insertTriaxialTestReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getTriaxialTestReport(id)?.let {
            reportDao.deleteTriaxialTestReport(it)
        }
    }
}