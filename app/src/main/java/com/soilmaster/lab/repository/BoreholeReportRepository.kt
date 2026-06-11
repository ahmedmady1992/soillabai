package com.soilmaster.lab.repository

import com.soilmaster.lab.data.ReportSummary

interface BoreholeReportRepository {
    suspend fun deleteReport(summary: ReportSummary, userId: String)
    suspend fun syncReport(summary: ReportSummary, userId: String): Result<Unit>
    suspend fun downloadReportDetails(summary: ReportSummary, userId: String): Result<Unit>
    suspend fun loadSampleData(boreholeId: String, userId: String)
}
