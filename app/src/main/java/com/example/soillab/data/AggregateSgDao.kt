package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggregate.AggregateSgTest
import com.example.soillab.aggregate.AggregateSgTestWithDetails
import com.example.soillab.aggregate.UnitWeightTest
import com.example.soillab.aggregate.UnitWeightTestWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface AggregateReportDao {

    // --- Aggregate SG ---
    @Transaction
    @Query("SELECT * FROM aggregate_sg_tests WHERE userId = :userId")
    fun getAllAggregateSgTestsWithDetails(userId: String): Flow<List<AggregateSgTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM aggregate_sg_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getAggregateSgTestById(testId: String, userId: String): AggregateSgTestWithDetails?

    @Delete
    suspend fun deleteAggregateSgTest(test: AggregateSgTest)


    // --- Unit Weight ---
    @Transaction
    @Query("SELECT * FROM unit_weight_tests WHERE userId = :userId")
    fun getAllUnitWeightTestsWithDetails(userId: String): Flow<List<UnitWeightTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM unit_weight_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getUnitWeightTestById(testId: String, userId: String): UnitWeightTestWithDetails?

    @Delete
    suspend fun deleteUnitWeightTest(test: UnitWeightTest)


    // --- NEW Safe DAO Methods ---

    // --- Aggregate SG ---
    @Transaction
    @Query("SELECT * FROM aggregate_sg_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getAggregateSgTest(testId: String, userId: String): AggregateSgTest?

    @Transaction
    @Query("SELECT * FROM aggregate_sg_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getAggregateSgTestsForBorehole(boreholeId: String, userId: String): Flow<List<AggregateSgTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAggregateSgTest(test: AggregateSgTest)

    @Query("DELETE FROM aggregate_sg_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteAggregateSgTestById(testId: String, userId: String)

    // --- Unit Weight ---
    @Transaction
    @Query("SELECT * FROM unit_weight_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getUnitWeightTest(testId: String, userId: String): UnitWeightTest?

    @Transaction
    @Query("SELECT * FROM unit_weight_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getUnitWeightTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnitWeightTest>>

    @Query("DELETE FROM unit_weight_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteUnitWeightTestById(testId: String, userId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUnitWeightTest(test: UnitWeightTest)

    @Transaction
    @Query("SELECT * FROM unit_weight_core_tests WHERE userId = :userId")
    fun getAllUnitWeightCoreTests(userId: String): Flow<List<UnitWeightCore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUnitWeightCoreTest(test: UnitWeightCore)

    @Query("DELETE FROM unit_weight_core_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteUnitWeightCoreTestById(testId: String, userId: String)
}
