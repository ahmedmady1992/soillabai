package com.example.soillab.data

import androidx.room.*
import com.example.soillab.correction.*
import kotlinx.coroutines.flow.Flow

@Dao
interface OversizeCorrectionDao {

    @Transaction
    @Query("SELECT * FROM oversize_correction_tests")
    fun getAllOversizeCorrectionTestsWithDetails(): Flow<List<OversizeCorrectionTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM oversize_correction_tests WHERE testId = :testId")
    suspend fun getOversizeCorrectionTestById(testId: String): OversizeCorrectionTestWithDetails?

    @Delete
    suspend fun deleteOversizeCorrectionTest(test: OversizeCorrectionTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM oversize_correction_tests WHERE testId = :testId")
    suspend fun getOversizeCorrectionTestWithDetails(testId: String): OversizeCorrectionTestWithDetails?

    @Transaction
    @Query("SELECT * FROM oversize_correction_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: OversizeCorrectionTest)

    @Query("DELETE FROM oversize_correction_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
