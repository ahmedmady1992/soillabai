package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ClayLumpsDao {

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests")
    fun getAllClayLumpsTestsWithDetails(): Flow<List<ClayLumpsTest>>

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE testId = :testId")
    suspend fun getClayLumpsTestById(testId: String): ClayLumpsTest?

    @Delete
    suspend fun deleteClayLumpsTest(test: ClayLumpsTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE testId = :testId")
    suspend fun getClayLumpsTestWithDetails(testId: String): ClayLumpsTest?

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<ClayLumpsTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: ClayLumpsTest)

    @Query("DELETE FROM clay_lumps_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
