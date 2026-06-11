package com.example.soillab.data

import androidx.room.*
import com.example.soillab.resilientmodulus.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ResilientModulusDao {

    @Transaction
    @Query("SELECT * FROM resilient_modulus_tests WHERE userId = :userId")
    fun getAllResilientModulusTestsWithDetails(userId: String): Flow<List<ResilientModulusTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM resilient_modulus_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getResilientModulusTestById(testId: String, userId: String): ResilientModulusTestWithDetails?

    @Delete
    suspend fun deleteResilientModulusTest(test: ResilientModulusTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM resilient_modulus_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getResilientModulusTestWithDetails(testId: String, userId: String): ResilientModulusTestWithDetails?

    @Transaction
    @Query("SELECT * FROM resilient_modulus_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ResilientModulusTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: ResilientModulusTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPoints(points: List<ModulusTestPointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: ResilientModulusResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: ResilientModulusTest,
        points: List<ModulusTestPointEntity>,
        result: ResilientModulusResult
    ) {
        insertTest(test)
        insertPoints(points)
        insertResult(result)
    }

    @Query("DELETE FROM resilient_modulus_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
