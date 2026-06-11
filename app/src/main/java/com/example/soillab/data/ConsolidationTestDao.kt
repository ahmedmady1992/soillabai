package com.example.soillab.data

import androidx.room.*
import com.example.soillab.consolidation.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsolidationTestDao {

    @Transaction
    @Query("SELECT * FROM consolidation_tests WHERE userId = :userId")
    fun getAllConsolidationTestsWithDetails(userId: String): Flow<List<ConsolidationTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM consolidation_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getConsolidationTestById(testId: String, userId: String): ConsolidationTestWithDetails?

    @Delete
    suspend fun deleteConsolidationTest(test: ConsolidationTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM consolidation_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getConsolidationTestWithDetails(testId: String, userId: String): ConsolidationTestWithDetails?

    @Transaction
    @Query("SELECT * FROM consolidation_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ConsolidationTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: ConsolidationTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<ConsolidationReadingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: ConsolidationResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: ConsolidationTest,
        readings: List<ConsolidationReadingEntity>,
        result: ConsolidationResult
    ) {
        insertTest(test)
        insertReadings(readings)
        insertResult(result)
    }

    @Query("DELETE FROM consolidation_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
