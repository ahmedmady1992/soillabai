package com.example.soillab.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface UnitWeightDao {

    @Query("SELECT * FROM unit_weight_core_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getUnitWeightTest(testId: String, userId: String): UnitWeightCore?

    @Query("SELECT * FROM unit_weight_core_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getUnitWeightTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnitWeightCore>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveUnitWeightTest(test: UnitWeightCore)

    @Query("DELETE FROM unit_weight_core_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
