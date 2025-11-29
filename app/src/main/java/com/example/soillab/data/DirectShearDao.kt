package com.example.soillab.data

import androidx.room.*
import com.example.soillab.directshear.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DirectShearDao {

    @Transaction
    @Query("SELECT * FROM direct_shear_tests")
    fun getAllDirectShearTestsWithDetails(): Flow<List<DirectShearTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM direct_shear_tests WHERE testId = :testId")
    suspend fun getDirectShearTestById(testId: String): DirectShearTestWithDetails?

    @Delete
    suspend fun deleteDirectShearTest(test: DirectShearTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM direct_shear_tests WHERE testId = :testId")
    suspend fun getDirectShearTestWithDetails(testId: String): DirectShearTestWithDetails?

    @Transaction
    @Query("SELECT * FROM direct_shear_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<DirectShearTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: DirectShearTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecimens(specimens: List<DirectShearSpecimenEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: DirectShearResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: DirectShearTest,
        specimens: List<DirectShearSpecimenEntity>,
        result: DirectShearResult
    ) {
        insertTest(test)
        insertSpecimens(specimens)
        insertResult(result)
    }

    @Query("DELETE FROM direct_shear_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
