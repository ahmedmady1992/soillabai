package com.example.soillab.triaxial.repo

import com.example.soillab.data.TriaxialDao
import com.example.soillab.triaxial.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

interface TriaxialRepository {
    fun getTestsForBorehole(boreholeId: String): Flow<List<TriaxialTestWithDetails>>
    suspend fun getTestById(id: String): TriaxialTestWithDetails?
    suspend fun getReportById(id: String): TriaxialTestReport?
    suspend fun saveTest(test: TriaxialTest, specimens: List<TriaxialSpecimenEntity>, result: TriaxialResult)
    suspend fun saveReport(report: TriaxialTestReport)
    suspend fun deleteTest(id: String)
}

class TriaxialRepositoryImpl @Inject constructor(
    private val triaxialDao: TriaxialDao
) : TriaxialRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<TriaxialTestWithDetails>> =
        triaxialDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): TriaxialTestWithDetails? =
        triaxialDao.getTriaxialTestWithDetails(id)

    override suspend fun getReportById(id: String): TriaxialTestReport? {
        return triaxialDao.getTriaxialTestWithDetails(id)?.toReport()
    }

    override suspend fun saveTest(test: TriaxialTest, specimens: List<TriaxialSpecimenEntity>, result: TriaxialResult) =
        triaxialDao.saveCompleteTest(test, specimens, result)

    override suspend fun saveReport(report: TriaxialTestReport) {
        val test = report.toTestEntity()
        val specimens = report.toSpecimenEntities()
        val result = report.toResultEntity()
        if (result != null) {
            triaxialDao.saveCompleteTest(test, specimens, result)
        }
    }

    override suspend fun deleteTest(id: String) {
        triaxialDao.deleteTestById(id)
    }

    // --- Mappers ---

    private fun TriaxialTestWithDetails.toReport(): TriaxialTestReport {
        return TriaxialTestReport(
            id = this.test.testId,
            boreholeId = this.test.boreholeId,
            testInfo = this.test.testInfo,
            data = TriaxialTestData(
                sampleDiameter = this.test.sampleDiameter,
                sampleHeight = this.test.sampleHeight,
                specimens = this.specimens.map { it.toPoint() }
            ),
            result = this.result?.toResultModel()
        )
    }

    private fun TriaxialSpecimenEntity.toPoint(): TriaxialSpecimenPoint {
        return TriaxialSpecimenPoint(
            id = this.specimenNumber,
            confiningStress = this.confiningStress,
            deviatorStress = this.deviatorStress
        )
    }

    private fun TriaxialResult.toResultModel(): TriaxialTestResult {
        return TriaxialTestResult(
            cohesion = this.cohesion,
            frictionAngle = this.frictionAngle,
            regressionPoints = this.regressionPoints
        )
    }

    private fun TriaxialTestReport.toTestEntity(): TriaxialTest {
        return TriaxialTest(
            testId = this.id,
            boreholeId = this.boreholeId,
            testInfo = this.testInfo,
            sampleDiameter = this.data.sampleDiameter,
            sampleHeight = this.data.sampleHeight
        )
    }

    private fun TriaxialTestReport.toSpecimenEntities(): List<TriaxialSpecimenEntity> {
        return this.data.specimens.map {
            TriaxialSpecimenEntity(
                testId = this.id,
                specimenNumber = it.id,
                confiningStress = it.confiningStress,
                deviatorStress = it.deviatorStress
            )
        }
    }

    private fun TriaxialTestReport.toResultEntity(): TriaxialResult? {
        val res = this.result ?: return null
        return TriaxialResult(
            testId = this.id,
            cohesion = res.cohesion,
            frictionAngle = res.frictionAngle,
            regressionPoints = res.regressionPoints
        )
    }
}
