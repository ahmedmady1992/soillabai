package com.example.soillab.data

import androidx.room.*
import com.example.soillab.dcp.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DcpDao {

    @Transaction
    @Query("SELECT * FROM dcp_tests")
    fun getAllDcpTestsWithDetails(): Flow<List<DcpTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM dcp_tests WHERE testId = :testId")
    suspend fun getDcpTestById(testId: String): DcpTestWithDetails?

    @Delete
    suspend fun deleteDcpTest(test: DcpTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM dcp_tests WHERE testId = :testId")
    suspend fun getDcpTestWithDetails(testId: String): DcpTestWithDetails?

    @Transaction
    @Query("SELECT * FROM dcp_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<DcpTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: DcpTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<DcpReadingEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: DcpResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: DcpTest,
        readings: List<DcpReadingEntity>,
        result: DcpResult
    ) {
        insertTest(test)
        insertReadings(readings)
        insertResult(result)
    }

    @Query("DELETE FROM dcp_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
