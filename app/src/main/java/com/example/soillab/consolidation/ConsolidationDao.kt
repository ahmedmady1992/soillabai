package com.example.soillab.consolidation

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsolidationDao {

    // --- GET ---
    @Transaction
    @Query("SELECT * FROM consolidation_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<ConsolidationTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM consolidation_tests WHERE testId = :id")
    suspend fun getTestById(id: String): ConsolidationTestWithDetails?

    // --- INSERT / UPDATE ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: ConsolidationTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<ConsolidationReadingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: ConsolidationResult)

    @Transaction
    suspend fun saveTestWithDetails(test: ConsolidationTest, readings: List<ConsolidationReadingEntity>, result: ConsolidationResult) {
        insertTest(test)
        // Clear old readings before inserting new ones to prevent orphans
        deleteReadingsForTest(test.testId)
        insertReadings(readings)
        insertResult(result)
    }

    // --- DELETE ---
    @Query("DELETE FROM consolidation_tests WHERE testId = :id")
    suspend fun deleteTestById(id: String)

    @Query("DELETE FROM consolidation_readings WHERE testId = :testId")
    suspend fun deleteReadingsForTest(testId: String)
}