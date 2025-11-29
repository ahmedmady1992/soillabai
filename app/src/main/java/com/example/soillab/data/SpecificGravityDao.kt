package com.example.soillab.data

import androidx.room.*
import com.example.soillab.specificgravity.SpecificGravityTest
import com.example.soillab.specificgravity.SpecificGravityTestWithDetails // Corrected import
import kotlinx.coroutines.flow.Flow

@Dao
interface SpecificGravityDao {

    @Transaction
    @Query("SELECT * FROM specific_gravity_tests")
    fun getAllSpecificGravityTestsWithDetails(): Flow<List<SpecificGravityTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM specific_gravity_tests WHERE testId = :testId")
    suspend fun getSpecificGravityTestById(testId: String): SpecificGravityTestWithDetails?

    @Delete
    suspend fun deleteSpecificGravityTest(test: SpecificGravityTest)


    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM specific_gravity_tests WHERE testId = :testId")
    suspend fun getSpecificGravityTest(testId: String): SpecificGravityTestWithDetails? // Changed return type

    @Transaction
    @Query("SELECT * FROM specific_gravity_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<SpecificGravityTestWithDetails>> // Changed return type

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: SpecificGravityTest)

    @Query("DELETE FROM specific_gravity_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)

}