package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ClayLumpsDao {

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE userId = :userId")
    fun getAllClayLumpsTestsWithDetails(userId: String): Flow<List<ClayLumpsTest>>

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getClayLumpsTestById(testId: String, userId: String): ClayLumpsTest?

    @Delete
    suspend fun deleteClayLumpsTest(test: ClayLumpsTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getClayLumpsTestWithDetails(testId: String, userId: String): ClayLumpsTest?

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ClayLumpsTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: ClayLumpsTest)

    @Query("DELETE FROM clay_lumps_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
