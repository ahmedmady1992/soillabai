package com.example.soillab.data

import androidx.room.*
import com.example.soillab.permeability.*
import kotlinx.coroutines.flow.Flow

@Dao
interface PermeabilityDao {

    @Transaction
    @Query("SELECT * FROM permeability_tests WHERE userId = :userId")
    fun getAllPermeabilityTestsWithDetails(userId: String): Flow<List<PermeabilityTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM permeability_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getPermeabilityTestById(testId: String, userId: String): PermeabilityTestWithDetails?

    @Delete
    suspend fun deletePermeabilityTest(test: PermeabilityTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM permeability_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getPermeabilityTestWithDetails(testId: String, userId: String): PermeabilityTestWithDetails?

    @Transaction
    @Query("SELECT * FROM permeability_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<PermeabilityTestWithDetails>>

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

    @Query("DELETE FROM permeability_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
