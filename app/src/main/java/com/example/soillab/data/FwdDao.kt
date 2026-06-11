package com.example.soillab.data

import androidx.room.*
import com.example.soillab.fwd.*
import kotlinx.coroutines.flow.Flow

@Dao
interface FwdDao {

    @Transaction
    @Query("SELECT * FROM fwd_tests WHERE userId = :userId")
    fun getAllFwdTestsWithDetails(userId: String): Flow<List<FwdTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM fwd_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getFwdTestById(testId: String, userId: String): FwdTestWithDetails?

    @Delete
    suspend fun deleteFwdTest(test: FwdTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM fwd_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getFwdTestWithDetails(testId: String, userId: String): FwdTestWithDetails?

    @Transaction
    @Query("SELECT * FROM fwd_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<FwdTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: FwdTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<FwdSensorReadingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: FwdResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: FwdTest,
        readings: List<FwdSensorReadingEntity>,
        result: FwdResult
    ) {
        insertTest(test)
        insertReadings(readings)
        insertResult(result)
    }

    @Query("DELETE FROM fwd_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
