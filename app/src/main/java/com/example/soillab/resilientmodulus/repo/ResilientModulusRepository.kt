package com.example.soillab.resilientmodulus.repo

import com.example.soillab.data.ReportDao
import com.example.soillab.data.ResilientModulusDao
import com.example.soillab.resilientmodulus.ResilientModulusReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface ResilientModulusRepository {
    val allReports: Flow<List<ResilientModulusReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>>
    suspend fun getReportById(id: String): ResilientModulusReport?
    suspend fun saveReport(report: ResilientModulusReport)
    suspend fun deleteReport(id: String)
}

class ResilientModulusRepositoryImpl @Inject constructor(
    private val reportDao: ResilientModulusDao
) : ResilientModulusRepository {

    override val allReports: Flow<List<ResilientModulusReport>> =
        reportDao.getAllResilientModulusReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>> =
        reportDao.getResilientModulusReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): ResilientModulusReport? =
        reportDao.getResilientModulusReport(id)

    override suspend fun saveReport(report: ResilientModulusReport) =
        reportDao.insertResilientModulusReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getResilientModulusReport(id)?.let {
            reportDao.deleteResilientModulusReport(it)
        }
    }
}