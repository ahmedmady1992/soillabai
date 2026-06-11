package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ClayLumpsDao {

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE userId = :userId")
    fun getAllClayLumpsTestsWithDetails(userId: String): Flow<List<ClayLumpsTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getClayLumpsTestById(testId: String, userId: String): ClayLumpsTestWithDetails?

    @Delete
    suspend fun deleteClayLumpsTest(test: ClayLumpsTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getClayLumpsTestWithDetails(testId: String, userId: String): ClayLumpsTestWithDetails?

    @Transaction
    @Query("SELECT * FROM clay_lumps_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ClayLumpsTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: ClayLumpsTest)

    @Transaction
    suspend fun saveCompleteTest(test: ClayLumpsTest, fractions: List<ClayLumpsFractionEntity>) {
        saveTest(test)
        deleteFractionsForTest(test.testId)
        insertFractions(fractions)
    }

    @Query("DELETE FROM clay_lumps_fractions WHERE testId = :testId")
    suspend fun deleteFractionsForTest(testId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFractions(fractions: List<ClayLumpsFractionEntity>)

    @Query("DELETE FROM clay_lumps_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
