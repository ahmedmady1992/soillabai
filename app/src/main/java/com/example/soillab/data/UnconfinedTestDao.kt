package com.example.soillab.data

import androidx.room.*
import com.example.soillab.unconfined.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UnconfinedTestDao {

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE userId = :userId")
    fun getAllUnconfinedTestsWithDetails(userId: String): Flow<List<UnconfinedTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getUnconfinedTestById(testId: String, userId: String): UnconfinedTestWithDetails?

    @Delete
    suspend fun deleteUnconfinedTest(test: UnconfinedTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getUnconfinedTestWithDetails(testId: String, userId: String): UnconfinedTestWithDetails?

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnconfinedTestWithDetails>>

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

    @Query("DELETE FROM unconfined_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
