package com.example.soillab.data

import androidx.room.*
import com.example.soillab.directshear.*
import kotlinx.coroutines.flow.Flow

@Dao
interface DirectShearDao {

    @Transaction
    @Query("SELECT * FROM direct_shear_tests WHERE userId = :userId")
    fun getAllDirectShearTestsWithDetails(userId: String): Flow<List<DirectShearTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM direct_shear_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getDirectShearTestById(testId: String, userId: String): DirectShearTestWithDetails?

    @Delete
    suspend fun deleteDirectShearTest(test: DirectShearTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM direct_shear_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getDirectShearTestWithDetails(testId: String, userId: String): DirectShearTestWithDetails?

    @Transaction
    @Query("SELECT * FROM direct_shear_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<DirectShearTestWithDetails>>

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

    @Query("DELETE FROM direct_shear_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
