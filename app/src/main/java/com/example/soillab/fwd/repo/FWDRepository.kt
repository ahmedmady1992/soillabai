package com.example.soillab.fwd.repo

import com.example.soillab.data.FwdDao
import com.example.soillab.data.ReportDao
import com.example.soillab.fwd.FwdReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface FwdRepository {
    val allReports: Flow<List<FwdReport>>
    fun getReportsForProject(projectId: String): Flow<List<FwdReport>>
    suspend fun getFwdReportById(id: String): FwdReport?
    suspend fun saveFwdReport(report: FwdReport)
    suspend fun deleteFwdReport(id: String)
}

class FwdRepositoryImpl @Inject constructor(
    private val reportDao: FwdDao
) : FwdRepository {

    override val allReports: Flow<List<FwdReport>> =
        reportDao.getAllFwdReports()

    override fun getReportsForProject(projectId: String): Flow<List<FwdReport>> =
        reportDao.getFwdReportsForProject(projectId)

    override suspend fun getFwdReportById(id: String): FwdReport? =
        reportDao.getFwdReportById(id)

    override suspend fun saveFwdReport(report: FwdReport) =
        reportDao.insertFwdReport(report)

    override suspend fun deleteFwdReport(id: String) {
        reportDao.getFwdReportById(id)?.let {
            reportDao.deleteFwdReport(it)
        }
    }
}