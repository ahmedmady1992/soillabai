package com.example.soillab.data

import androidx.room.*
import com.example.soillab.hydrometer.*
import kotlinx.coroutines.flow.Flow

@Dao
interface HydrometerDao {

    @Transaction
    @Query("SELECT * FROM hydrometer_tests")
    fun getAllHydrometerTestsWithDetails(): Flow<List<HydrometerTestDetails>>

    @Transaction
    @Query("SELECT * FROM hydrometer_tests WHERE testId = :testId")
    suspend fun getHydrometerTestById(testId: String): HydrometerTestDetails?

    @Delete
    suspend fun deleteHydrometerTest(test: HydrometerTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM hydrometer_tests WHERE testId = :testId")
    suspend fun getHydrometerTestWithDetails(testId: String): HydrometerTestDetails?

    @Transaction
    @Query("SELECT * FROM hydrometer_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<HydrometerTestDetails>>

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

    @Query("DELETE FROM hydrometer_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)


}
