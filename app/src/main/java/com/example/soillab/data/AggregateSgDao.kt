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
    @Query("SELECT * FROM aggregate_sg_tests")
    fun getAllAggregateSgTestsWithDetails(): Flow<List<AggregateSgTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM aggregate_sg_tests WHERE testId = :testId")
    suspend fun getAggregateSgTestById(testId: String): AggregateSgTestWithDetails?

    @Delete
    suspend fun deleteAggregateSgTest(test: AggregateSgTest)


    // --- Unit Weight ---
    @Transaction
    @Query("SELECT * FROM unit_weight_tests")
    fun getAllUnitWeightTestsWithDetails(): Flow<List<UnitWeightTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM unit_weight_tests WHERE testId = :testId")
    suspend fun getUnitWeightTestById(testId: String): UnitWeightTestWithDetails?

    @Delete
    suspend fun deleteUnitWeightTest(test: UnitWeightTest)


    // --- NEW Safe DAO Methods ---

    // --- Aggregate SG ---
    @Transaction
    @Query("SELECT * FROM aggregate_sg_tests WHERE testId = :testId")
    suspend fun getAggregateSgTest(testId: String): AggregateSgTest?

    @Transaction
    @Query("SELECT * FROM aggregate_sg_tests WHERE boreholeId = :boreholeId")
    fun getAggregateSgTestsForBorehole(boreholeId: String): Flow<List<AggregateSgTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveAggregateSgTest(test: AggregateSgTest)

    @Query("DELETE FROM aggregate_sg_tests WHERE testId = :testId")
    suspend fun deleteAggregateSgTestById(testId: String)

    // --- Unit Weight ---
    @Transaction
    @Query("SELECT * FROM unit_weight_tests WHERE testId = :testId")
    suspend fun getUnitWeightTest(testId: String): UnitWeightTest?

    @Transaction
    @Query("SELECT * FROM unit_weight_tests WHERE boreholeId = :boreholeId")
    fun getUnitWeightTestsForBorehole(boreholeId: String): Flow<List<UnitWeightTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUnitWeightTest(test: UnitWeightTest)

    @Query("DELETE FROM unit_weight_tests WHERE testId = :testId")
    suspend fun deleteUnitWeightTestById(testId: String)
}
