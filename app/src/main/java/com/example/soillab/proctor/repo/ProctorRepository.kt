package com.example.soillab.proctor.repo

import com.example.soillab.data.ProctorDao
import com.example.soillab.data.ReportDao
import com.example.soillab.proctor.ProctorReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface ProctorRepository {
    val allReports: Flow<List<ProctorReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>>
    suspend fun getReportById(id: String): ProctorReport?
    suspend fun saveReport(report: ProctorReport)
    suspend fun deleteReport(reportId: String)
}

class ProctorRepositoryImpl @Inject constructor(
    private val reportDao: ProctorDao
) : ProctorRepository {

    override val allReports: Flow<List<ProctorReport>> =
        reportDao.getAllProctorReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>> =
        reportDao.getProctorReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): ProctorReport? =
        reportDao.getProctorReport(id)

    override suspend fun saveReport(report: ProctorReport) =
        reportDao.insertProctorReport(report)

    override suspend fun deleteReport(reportId: String) {
        reportDao.getProctorReport(reportId)?.let {
            reportDao.deleteProctorReport(it)
        }
    }
}