package com.example.soillab.data

import androidx.room.*
import com.example.soillab.fielddensity.SandConeTest
import kotlinx.coroutines.flow.Flow

@Dao
interface SandConeDao {

    @Transaction
    @Query("SELECT * FROM sand_cone_tests WHERE userId = :userId")
    fun getAllSandConeTests(userId: String): Flow<List<SandConeTest>>

    @Transaction
    @Query("SELECT * FROM sand_cone_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getSandConeTestById(testId: String, userId: String): SandConeTest?

    @Delete
    suspend fun deleteSandConeTest(test: SandConeTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM sand_cone_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getSandConeTest(testId: String, userId: String): SandConeTest?

    @Transaction
    @Query("SELECT * FROM sand_cone_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SandConeTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: SandConeTest)

    @Query("DELETE FROM sand_cone_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)

}