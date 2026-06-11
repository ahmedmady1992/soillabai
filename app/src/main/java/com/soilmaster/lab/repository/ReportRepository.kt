package com.soilmaster.lab.repository

import com.soilmaster.lab.data.ReportSummary

interface ReportRepository {
    suspend fun deleteReport(summary: ReportSummary, userId: String)
}
