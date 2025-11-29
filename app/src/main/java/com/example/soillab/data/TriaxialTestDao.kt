package com.example.soillab.data

import androidx.room.*
import com.example.soillab.triaxial.*
import kotlinx.coroutines.flow.Flow

@Dao
interface TriaxialTestDao {

    @Transaction
    @Query("SELECT * FROM triaxial_tests")
    fun getAllTriaxialTestsWithDetails(): Flow<List<TriaxialTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM triaxial_tests WHERE testId = :testId")
    suspend fun getTriaxialTestById(testId: String): TriaxialTestWithDetails?

    @Delete
    suspend fun deleteTriaxialTest(test: TriaxialTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM triaxial_tests WHERE testId = :testId")
    suspend fun getTriaxialTestWithDetails(testId: String): TriaxialTestWithDetails?

    @Transaction
    @Query("SELECT * FROM triaxial_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<TriaxialTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: TriaxialTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecimens(specimens: List<TriaxialSpecimenEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: TriaxialResult)

    @Transaction
    suspend fun saveCompleteTest(
        test: TriaxialTest,
        specimens: List<TriaxialSpecimenEntity>,
        result: TriaxialResult
    ) {
        insertTest(test)
        insertSpecimens(specimens)
        insertResult(result)
    }

    @Query("DELETE FROM triaxial_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
