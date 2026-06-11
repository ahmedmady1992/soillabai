package com.example.soillab.data

import androidx.room.*
import com.example.soillab.hydrometer.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HydrometerDao {

    @Transaction
    @Query("SELECT * FROM hydrometer_tests WHERE userId = :userId")
    fun getAllHydrometerTestsWithDetails(userId: String): Flow<List<HydrometerTestDetails>>

    @Transaction
    @Query("SELECT * FROM hydrometer_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getHydrometerTestById(testId: String, userId: String): HydrometerTestDetails?

    @Delete
    suspend fun deleteHydrometerTest(test: HydrometerTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM hydrometer_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getHydrometerTestWithDetails(testId: String, userId: String): HydrometerTestDetails?

    @Transaction
    @Query("SELECT * FROM hydrometer_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<HydrometerTestDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: HydrometerTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<HydrometerReadingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: HydrometerResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: HydrometerTest,
        readings: List<HydrometerReadingEntity>,
        result: HydrometerResult
    ) {
        deleteReadingsForTest(test.testId)
        insertTest(test)
        insertReadings(readings)
        insertResult(result)
    }

    @Query("DELETE FROM hydrometer_readings WHERE testId = :testId")
    suspend fun deleteReadingsForTest(testId: String)

    @Query("DELETE FROM hydrometer_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)


}
