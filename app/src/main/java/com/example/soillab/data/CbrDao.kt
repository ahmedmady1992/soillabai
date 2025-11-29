package com.example.soillab.data

import androidx.room.*
import com.example.soillab.cbr.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CbrDao {

    @Transaction
    @Query("SELECT * FROM cbr_tests")
    fun getAllCbrTestsWithDetails(): Flow<List<CbrTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM cbr_tests WHERE testId = :testId")
    suspend fun getCbrTestById(testId: String): CbrTestWithDetails?

    @Delete
    suspend fun deleteCbrTest(test: CbrTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM cbr_tests WHERE testId = :testId")
    suspend fun getCbrTestWithDetails(testId: String): CbrTestWithDetails?

    @Transaction
    @Query("SELECT * FROM cbr_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<CbrTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: CbrTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDataPoints(points: List<CbrDataPointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: CbrResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: CbrTest,
        points: List<CbrDataPointEntity>,
        result: CbrResult
    ) {
        insertTest(test)
        insertDataPoints(points)
        insertResult(result)
    }

    @Query("DELETE FROM cbr_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
