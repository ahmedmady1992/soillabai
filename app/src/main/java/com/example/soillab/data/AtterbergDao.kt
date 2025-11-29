package com.example.soillab.data

import androidx.room.*
import com.example.soillab.liquidlimittest.*
import kotlinx.coroutines.flow.Flow

@Dao
interface AtterbergDao {

    @Transaction
    @Query("SELECT * FROM atterberg_tests")
    fun getAllAtterbergTestsWithDetails(): Flow<List<AtterbergTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM atterberg_tests WHERE testId = :testId")
    suspend fun getAtterbergTestById(testId: String): AtterbergTestWithDetails?
    
    @Delete
    suspend fun deleteAtterbergTest(test: AtterbergTest)

    // --- الدوال الجديدة الآمنة ---

    @Transaction
    @Query("SELECT * FROM atterberg_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<AtterbergTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: AtterbergTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLlSamples(samples: List<LiquidLimitSampleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlSamples(samples: List<PlasticLimitSampleEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: AtterbergResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: AtterbergTest,
        llSamples: List<LiquidLimitSampleEntity>,
        plSamples: List<PlasticLimitSampleEntity>,
        result: AtterbergResult
    ) {
        insertTest(test)
        insertLlSamples(llSamples)
        insertPlSamples(plSamples)
        insertResult(result)
    }
    
    @Query("DELETE FROM atterberg_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}