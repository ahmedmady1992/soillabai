package com.example.soillab.repository

import com.example.soillab.data.ReportSummary

interface BoreholeReportRepository {
    suspend fun deleteReport(summary: ReportSummary, userId: String)
    suspend fun loadSampleData(boreholeId: String, userId: String)
}
