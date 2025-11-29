package com.example.soillab.consolidation.repo

import com.example.soillab.data.ConsolidationDao
import com.example.soillab.consolidation.*
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ConsolidationRepositoryImpl @Inject constructor(
    private val consolidationDao: ConsolidationDao
) : ConsolidationRepository {

    override fun getTestsForBorehole(boreholeId: String): Flow<List<ConsolidationTestWithDetails>> =
        consolidationDao.getTestsForBorehole(boreholeId)

    override suspend fun getTestById(id: String): ConsolidationTestWithDetails? =
        consolidationDao.getConsolidationTestWithDetails(id)

    override suspend fun saveTest(test: ConsolidationTest, readings: List<ConsolidationReadingEntity>, result: ConsolidationResult) =
        consolidationDao.saveCompleteTest(test, readings, result)

    override suspend fun deleteTest(id: String) {
        consolidationDao.deleteTestById(id)
    }
}
