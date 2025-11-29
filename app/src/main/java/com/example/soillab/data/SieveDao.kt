package com.example.soillab.data

import androidx.room.*
import com.example.soillab.sieveanalysis.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SieveDao {

    @Transaction
    @Query("SELECT * FROM sieve_tests")
    fun getAllSieveTestsWithDetails(): Flow<List<SieveTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM sieve_tests WHERE testId = :testId")
    suspend fun getSieveTestWithDetailsById(testId: String): SieveTestWithDetails?

    @Delete
    suspend fun deleteSieveTest(test: SieveTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM sieve_tests WHERE testId = :testId")
    suspend fun getSieveTestWithDetails(testId: String): SieveTestWithDetails?

    @Transaction
    @Query("SELECT * FROM sieve_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<SieveTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: SieveTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSieves(sieves: List<SieveEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: SieveResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: SieveTest,
        sieves: List<SieveEntity>,
        result: SieveResult
    ) {
        insertTest(test)
        insertSieves(sieves)
        insertResult(result)
    }

    @Query("DELETE FROM sieve_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)


}
