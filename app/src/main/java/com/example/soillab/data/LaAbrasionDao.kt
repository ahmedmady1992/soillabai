package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.LaAbrasionTest
import kotlinx.coroutines.flow.Flow

@Dao
interface LaAbrasionDao {

    @Transaction
    @Query("SELECT * FROM la_abrasion_tests")
    fun getAllLaAbrasionTestsWithDetails(): Flow<List<LaAbrasionTest>>

    @Transaction
    @Query("SELECT * FROM la_abrasion_tests WHERE testId = :testId")
    suspend fun getLaAbrasionTestById(testId: String): LaAbrasionTest?

    @Delete
    suspend fun deleteLaAbrasionTest(test: LaAbrasionTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM la_abrasion_tests WHERE testId = :testId")
    suspend fun getLaAbrasionTestWithDetails(testId: String): LaAbrasionTest?

    @Transaction
    @Query("SELECT * FROM la_abrasion_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<LaAbrasionTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: LaAbrasionTest)

    @Query("DELETE FROM la_abrasion_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
