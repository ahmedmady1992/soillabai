package com.example.soillab.consolidation.repo

import com.example.soillab.consolidation.ConsolidationTestReport
import java.util.UUID

interface ConsolidationRepository {
    suspend fun saveReport(report: ConsolidationTestReport)
    suspend fun getReportById(reportId: String): ConsolidationTestReport?
}