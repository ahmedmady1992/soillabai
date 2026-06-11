package com.example.soillab.consolidation.repo

import com.example.soillab.consolidation.*
import kotlinx.coroutines.flow.Flow

interface ConsolidationRepository {
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ConsolidationTestWithDetails>>
    suspend fun getTestById(id: String, userId: String): ConsolidationTestWithDetails?
    suspend fun saveTest(test: ConsolidationTest, readings: List<ConsolidationReadingEntity>, result: ConsolidationResult)
    suspend fun deleteTest(id: String, userId: String)
}
