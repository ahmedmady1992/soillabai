package com.example.soillab.strength.repo

import com.example.soillab.data.MaterialStrengthDao
import com.example.soillab.data.ReportDao
import com.example.soillab.strength.MaterialStrengthReport
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface MaterialStrengthRepository {
    val allReports: Flow<List<MaterialStrengthReport>>
    fun getReportsForBorehole(boreholeId: String): Flow<List<MaterialStrengthReport>>
    suspend fun getReportById(id: String): MaterialStrengthReport?
    suspend fun saveReport(report: MaterialStrengthReport)
    suspend fun deleteReport(id: String)
}

class MaterialStrengthRepositoryImpl @Inject constructor(
    private val reportDao: MaterialStrengthDao
) : MaterialStrengthRepository {

    override val allReports: Flow<List<MaterialStrengthReport>> =
        reportDao.getAllMaterialStrengthReports()

    override fun getReportsForBorehole(boreholeId: String): Flow<List<MaterialStrengthReport>> =
        reportDao.getMaterialStrengthReportsForBorehole(boreholeId)

    override suspend fun getReportById(id: String): MaterialStrengthReport? =
        reportDao.getMaterialStrengthReportById(id)

    override suspend fun saveReport(report: MaterialStrengthReport) =
        reportDao.insertMaterialStrengthReport(report)

    override suspend fun deleteReport(id: String) {
        reportDao.getMaterialStrengthReportById(id)?.let {
            reportDao.deleteMaterialStrengthReport(it)
        }
    }
}