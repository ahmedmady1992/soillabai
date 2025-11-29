package com.example.soillab.data

import androidx.room.*
import com.example.soillab.relativesandtest.RelativeDensityTest
import kotlinx.coroutines.flow.Flow

@Dao
interface RelativeDensityDao {

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM relative_density_tests WHERE testId = :testId")
    suspend fun getRelativeDensityTest(testId: String): RelativeDensityTest?

    @Transaction
    @Query("SELECT * FROM relative_density_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<RelativeDensityTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: RelativeDensityTest)

    @Query("DELETE FROM relative_density_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)


}
