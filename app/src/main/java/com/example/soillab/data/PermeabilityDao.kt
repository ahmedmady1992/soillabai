package com.example.soillab.data

import androidx.room.*
import com.example.soillab.permeability.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PermeabilityDao {

    @Transaction
    @Query("SELECT * FROM permeability_tests")
    fun getAllPermeabilityTestsWithDetails(): Flow<List<PermeabilityTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM permeability_tests WHERE testId = :testId")
    suspend fun getPermeabilityTestById(testId: String): PermeabilityTestWithDetails?

    @Delete
    suspend fun deletePermeabilityTest(test: PermeabilityTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM permeability_tests WHERE testId = :testId")
    suspend fun getPermeabilityTestWithDetails(testId: String): PermeabilityTestWithDetails?

    @Transaction
    @Query("SELECT * FROM permeability_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<PermeabilityTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: PermeabilityTest)

    @Transaction
    suspend fun saveCompleteTest(
        test: PermeabilityTest,
        result: PermeabilityResult
    ) {
        test.result = result
        insertTest(test)
    }

    @Query("DELETE FROM permeability_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
