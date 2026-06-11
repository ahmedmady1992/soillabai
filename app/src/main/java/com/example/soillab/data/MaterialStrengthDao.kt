package com.example.soillab.data

import androidx.room.*
import com.example.soillab.strength.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MaterialStrengthDao {

    @Transaction
    @Query("SELECT * FROM material_strength_tests WHERE userId = :userId")
    fun getAllMaterialStrengthTestsWithDetails(userId: String): Flow<List<MaterialStrengthTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM material_strength_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getMaterialStrengthTestById(testId: String, userId: String): MaterialStrengthTestWithDetails?

    @Delete
    suspend fun deleteMaterialStrengthTest(test: MaterialStrengthTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM material_strength_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getMaterialStrengthTestWithDetails(testId: String, userId: String): MaterialStrengthTestWithDetails?

    @Transaction
    @Query("SELECT * FROM material_strength_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<MaterialStrengthTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: MaterialStrengthTest)

    @Transaction
    suspend fun saveCompleteTest(
        test: MaterialStrengthTest,
        result: MaterialStrengthResult
    ) {
        test.result = result
        insertTest(test)
    }

    @Query("DELETE FROM material_strength_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
