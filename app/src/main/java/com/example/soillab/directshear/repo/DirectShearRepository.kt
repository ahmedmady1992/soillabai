package com.example.soillab.directshear.repo

import com.example.soillab.data.DirectShearDao
import com.example.soillab.data.ReportDao
import com.example.soillab.directshear.DirectShearReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface DirectShearRepository {
    val allReports: Flow<List<DirectShearReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<DirectShearReport>>
    suspend fun getReportById(id: String): DirectShearReport?
    suspend fun saveReport(report: DirectShearReport)
    suspend fun deleteReport(id: String)
}

class DirectShearRepositoryImpl @Inject constructor(
    private val reportDao: DirectShearDao
) : DirectShearRepository {

    override val allReports: Flow<List<DirectShearReport>> =
        reportDao.getAllDirectShearReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<DirectShearReport>> =
        reportDao.getDirectShearReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): DirectShearReport? =
        reportDao.getDirectShearReport(id)

    override suspend fun saveReport(report: DirectShearReport) =
        reportDao.insertDirectShearReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getDirectShearReport(id)?.let {
            reportDao.deleteDirectShearReport(it)
        }
    }
}