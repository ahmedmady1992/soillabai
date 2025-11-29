package com.example.soillab.aggregate.repo

import com.example.soillab.aggregate.UnitWeightReport
import com.example.soillab.data.AggregateReportDao
import javax.inject.Inject
import javax.inject.Singleton

interface AggregateUnitWeightRepository {
    suspend fun saveReport(report: UnitWeightReport)
    suspend fun getReportById(reportId: String): UnitWeightReport?
}

@Singleton
class AggregateUnitWeightRepositoryImpl @Inject constructor(
    private val aggregateReportDao: AggregateReportDao
) : AggregateUnitWeightRepository {
    override suspend fun saveReport(report: UnitWeightReport) {
        aggregateReportDao.insertUnitWeightReport(report)
    }

    override suspend fun getReportById(reportId: String): UnitWeightReport? {
        return aggregateReportDao.getUnitWeightReportById(reportId)
    }
}
