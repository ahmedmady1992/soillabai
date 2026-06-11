package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SandEquivalentDao {

    @Transaction
    @Query("SELECT * FROM sand_equivalent_tests WHERE userId = :userId")
    fun getAllSandEquivalentTestsWithDetails(userId: String): Flow<List<SandEquivalentTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM sand_equivalent_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getSandEquivalentTestById(testId: String, userId: String): SandEquivalentTestWithDetails?

    @Delete
    suspend fun deleteSandEquivalentTest(test: SandEquivalentTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM sand_equivalent_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getSandEquivalentTestWithDetails(testId: String, userId: String): SandEquivalentTestWithDetails?

    @Transaction
    @Query("SELECT * FROM sand_equivalent_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SandEquivalentTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: SandEquivalentTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReadings(readings: List<SandEquivalentReadingEntity>)

    @Query("DELETE FROM sand_equivalent_readings WHERE testId = :testId")
    suspend fun deleteReadingsForTest(testId: String)

    @Transaction
    suspend fun saveCompleteTest(
        test: SandEquivalentTest,
        readings: List<SandEquivalentReadingEntity>
    ) {
        deleteReadingsForTest(test.testId)
        saveTest(test)
        insertReadings(readings)
    }

    @Query("DELETE FROM sand_equivalent_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}