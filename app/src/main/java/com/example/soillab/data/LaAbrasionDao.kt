package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.LaAbrasionTest
import kotlinx.coroutines.flow.Flow

@Dao
interface LaAbrasionDao {

    @Transaction
    @Query("SELECT * FROM la_abrasion_tests WHERE userId = :userId")
    fun getAllLaAbrasionTestsWithDetails(userId: String): Flow<List<LaAbrasionTest>>

    @Transaction
    @Query("SELECT * FROM la_abrasion_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getLaAbrasionTestById(testId: String, userId: String): LaAbrasionTest?

    @Delete
    suspend fun deleteLaAbrasionTest(test: LaAbrasionTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM la_abrasion_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getLaAbrasionTestWithDetails(testId: String, userId: String): LaAbrasionTest?

    @Transaction
    @Query("SELECT * FROM la_abrasion_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<LaAbrasionTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: LaAbrasionTest)

    @Query("DELETE FROM la_abrasion_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
