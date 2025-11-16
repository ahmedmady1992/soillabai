package com.example.soillab.fwd.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.fwd.FwdReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface FwdRepository {
    val allReports: Flow<List<FwdReport>>
    fun getReportsForProject(projectId: String): Flow<List<FwdReport>>
    suspend fun getReportById(id: String): FwdReport?
    suspend fun saveReport(report: FwdReport)
    suspend fun deleteReport(id: String)
}

class FwdRepositoryImpl @Inject constructor(
    private val reportDao: ReportDao
) : FwdRepository {

    override val allReports: Flow<List<FwdReport>> =
        reportDao.getAllFwdReports()

    override fun getReportsForProject(projectId: String): Flow<List<FwdReport>> =
        reportDao.getFwdReportsForProject(projectId)

    override suspend fun getReportById(id: String): FwdReport? =
        reportDao.getFwdReportById(id)

    override suspend fun saveReport(report: FwdReport) =
        reportDao.insertFwdReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getFwdReportById(id)?.let {
            reportDao.deleteFwdReport(it)
        }
    }
}