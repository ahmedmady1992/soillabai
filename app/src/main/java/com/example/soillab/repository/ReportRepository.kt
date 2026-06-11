package com.example.soillab.repository

import com.example.soillab.data.ReportSummary

interface ReportRepository {
    suspend fun deleteReport(summary: ReportSummary, userId: String)
}
