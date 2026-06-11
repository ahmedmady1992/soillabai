package com.soilmaster.lab.data

import androidx.room.*
import com.soilmaster.lab.correction.*
import kotlinx.coroutines.flow.Flow

@Dao
interface OversizeCorrectionDao {

    @Transaction
    @Query("SELECT * FROM oversize_correction_tests WHERE userId = :userId")
    fun getAllOversizeCorrectionTestsWithDetails(userId: String): Flow<List<OversizeCorrectionTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM oversize_correction_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getOversizeCorrectionTestById(testId: String, userId: String): OversizeCorrectionTestWithDetails?

    @Delete
    suspend fun deleteOversizeCorrectionTest(test: OversizeCorrectionTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM oversize_correction_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getOversizeCorrectionTestWithDetails(testId: String, userId: String): OversizeCorrectionTestWithDetails?

    @Transaction
    @Query("SELECT * FROM oversize_correction_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<OversizeCorrectionTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: OversizeCorrectionTest)

    @Query("DELETE FROM oversize_correction_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
