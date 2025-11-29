package com.example.soillab.data

import androidx.room.*
import com.example.soillab.unconfined.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UnconfinedTestDao {

    @Transaction
    @Query("SELECT * FROM unconfined_tests")
    fun getAllUnconfinedTestsWithDetails(): Flow<List<UnconfinedTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE testId = :testId")
    suspend fun getUnconfinedTestById(testId: String): UnconfinedTestWithDetails?

    @Delete
    suspend fun deleteUnconfinedTest(test: UnconfinedTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE testId = :testId")
    suspend fun getUnconfinedTestWithDetails(testId: String): UnconfinedTestWithDetails?

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<UnconfinedTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: UnconfinedTest)

    @Transaction
    suspend fun saveCompleteTest(
        test: UnconfinedTest,
        result: UnconfinedTestResult
    ) {
        test.result = result
        insertTest(test)
    }

    @Query("DELETE FROM unconfined_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
