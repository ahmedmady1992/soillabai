package com.example.soillab.data

import androidx.room.*
import com.example.soillab.proctor.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ProctorDao {

    @Transaction
    @Query("SELECT * FROM proctor_tests")
    fun getAllProctorTestsWithDetails(): Flow<List<ProctorTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM proctor_tests WHERE testId = :testId")
    suspend fun getProctorTestById(testId: String): ProctorTestWithDetails?

    @Delete
    suspend fun deleteProctorTest(test: ProctorTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM proctor_tests WHERE testId = :testId")
    suspend fun getProctorTestWithDetails(testId: String): ProctorTestWithDetails?

    @Transaction
    @Query("SELECT * FROM proctor_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<ProctorTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: ProctorTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDataPoints(points: List<ProctorDataPointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: ProctorResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: ProctorTest,
        points: List<ProctorDataPointEntity>,
        result: ProctorResult
    ) {
        insertTest(test)
        insertDataPoints(points)
        insertResult(result)
    }

    @Query("DELETE FROM proctor_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
