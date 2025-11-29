package com.example.soillab.data

import androidx.room.*
import com.example.soillab.strength.*
import kotlinx.coroutines.flow.Flow

@Dao
interface MaterialStrengthDao {

    @Transaction
    @Query("SELECT * FROM material_strength_tests")
    fun getAllMaterialStrengthTestsWithDetails(): Flow<List<MaterialStrengthTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM material_strength_tests WHERE testId = :testId")
    suspend fun getMaterialStrengthTestById(testId: String): MaterialStrengthTestWithDetails?

    @Delete
    suspend fun deleteMaterialStrengthTest(test: MaterialStrengthTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM material_strength_tests WHERE testId = :testId")
    suspend fun getMaterialStrengthTestWithDetails(testId: String): MaterialStrengthTestWithDetails?

    @Transaction
    @Query("SELECT * FROM material_strength_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<MaterialStrengthTestWithDetails>>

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

    @Query("DELETE FROM material_strength_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
