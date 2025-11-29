package com.example.soillab.consolidation.repo

import com.example.soillab.consolidation.ConsolidationDao
import com.example.soillab.consolidation.ConsolidationTestReport // Corrected import
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConsolidationRepositoryImpl @Inject constructor(
    private val consolidationDao: ConsolidationDao
) : ConsolidationRepository {
    override suspend fun saveReport(report: ConsolidationTestReport) {
        consolidationDao.insertConsolidationTest(report)
    }

    override suspend fun getReportById(reportId: String): ConsolidationTestReport? {
        return consolidationDao.getConsolidationTestById(reportId)
    }
}