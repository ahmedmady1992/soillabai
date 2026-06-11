package com.example.soillab.triaxial.repo

import android.util.Log
import com.example.soillab.data.TriaxialDao
import com.example.soillab.sync.FirestoreSyncManager
import com.example.soillab.triaxial.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

interface TriaxialRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<TriaxialTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): TriaxialTestWithDetails?
    suspend fun getReportById(id: String, userId: String): TriaxialTestReport?
    suspend fun saveTest(test: TriaxialTest, specimens: List<TriaxialSpecimenEntity>, result: TriaxialResult)
    suspend fun saveReport(report: TriaxialTestReport)
    suspend fun deleteTest(id: String, userId: String)
}

@Singleton
class TriaxialRepositoryImpl @Inject constructor(
    private val triaxialDao: TriaxialDao,
    private val syncManager: FirestoreSyncManager
) : TriaxialRepository {

    private val repositoryScope = CoroutineScope(Dispatchers.IO)

    override fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<TriaxialTestWithDetails>> =
        triaxialDao.getTestsForBorehole(boreholeId, userId)

    override suspend fun getTestById(id: String, userId: String): TriaxialTestWithDetails? =
        triaxialDao.getTriaxialTestWithDetails(id, userId)

    override suspend fun getReportById(id: String, userId: String): TriaxialTestReport? {
        return triaxialDao.getTriaxialTestWithDetails(id, userId)?.toReport()
    }

    override suspend fun saveTest(test: TriaxialTest, specimens: List<TriaxialSpecimenEntity>, result: TriaxialResult) {
        // 1. Save Locally
        triaxialDao.saveCompleteTest(test, specimens, result)
        
        // 2. Sync to Cloud
        repositoryScope.launch {
            try {
                val details = triaxialDao.getTriaxialTestWithDetails(test.testId, test.userId)
                if (details != null) {
                    val path = "users/${test.userId}/reports"
                    syncManager.syncDocument(path, test.testId, details)
                }
            } catch (e: Exception) {
                Log.w("TriaxialRepo", "Cloud sync failed for test: ${test.testId}", e)
            }
        }
    }

    override suspend fun saveReport(report: TriaxialTestReport) {
        val test = report.toTestEntity()
        val specimens = report.toSpecimenEntities()
        val result = report.toResultEntity()
        if (result != null) {
            saveTest(test, specimens, result)
        }
    }

    override suspend fun deleteTest(id: String, userId: String) {
        // 1. Delete Locally
        triaxialDao.deleteTestById(id, userId)
        
        // 2. Delete from Cloud
        repositoryScope.launch {
            try {
                val path = "users/$userId/reports"
                syncManager.deleteDocument(path, id)
            } catch (e: Exception) {
                Log.w("TriaxialRepo", "Cloud delete failed for test: $id", e)
            }
        }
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
