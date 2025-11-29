package com.example.soillab.data

import androidx.room.*
import com.example.soillab.fielddensity.SandConeTest
import kotlinx.coroutines.flow.Flow

@Dao
interface SandConeDao {

    @Transaction
    @Query("SELECT * FROM sand_cone_tests")
    fun getAllSandConeTests(): Flow<List<SandConeTest>>

    @Transaction
    @Query("SELECT * FROM sand_cone_tests WHERE testId = :testId")
    suspend fun getSandConeTestById(testId: String): SandConeTest?

    @Delete
    suspend fun deleteSandConeTest(test: SandConeTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM sand_cone_tests WHERE testId = :testId")
    suspend fun getSandConeTest(testId: String): SandConeTest?

    @Transaction
    @Query("SELECT * FROM sand_cone_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<SandConeTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: SandConeTest)

    @Query("DELETE FROM sand_cone_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)

}