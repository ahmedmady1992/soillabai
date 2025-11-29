package com.example.soillab.data

import androidx.room.*
import com.example.soillab.cbr.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CbrDao {

    // --- Single Sample Test ---
    @Transaction
    @Query("SELECT * FROM cbr_tests WHERE testId = :testId")
    suspend fun getCbrTestById(testId: String): CbrTestWithDetails?

    @Transaction
    @Query("SELECT * FROM cbr_tests WHERE testId = :testId")
    fun getCbrTestWithDetailsFlow(testId: String): Flow<CbrTestWithDetails?>


    @Transaction
    @Query("SELECT * FROM cbr_tests")
    fun getAllCbrTestsWithDetails(): Flow<List<CbrTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTest(test: CbrTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDataPoints(points: List<CbrDataPointEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResult(result: CbrResult)

    @Transaction
    suspend fun saveCompleteTest(test: CbrTest, points: List<CbrDataPointEntity>, result: CbrResult?) {
        insertTest(test)
        // Clear old points before inserting new ones to prevent conflicts
        deleteDataPointsForTest(test.testId)
        insertDataPoints(points)
        result?.let { insertResult(it) }
    }

    @Query("DELETE FROM cbr_data_points WHERE testId = :testId")
    suspend fun deleteDataPointsForTest(testId: String)

    @Query("DELETE FROM cbr_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)


    // --- NEW: Design CBR Test ---

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDesignTest(designTest: DesignCbrTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecimens(specimens: List<CbrSpecimen>)

    @Transaction
    @Query("SELECT * FROM design_cbr_tests WHERE designTestId = :designTestId")
    suspend fun getDesignTestWithDetails(designTestId: String): DesignCbrTestWithDetails?

    @Transaction
    suspend fun saveCompleteDesignTest(
        designTest: DesignCbrTest,
        specimensWithPoints: List<CbrSpecimenWithPoints>
    ) {
        insertDesignTest(designTest)
        // Insert all specimens
        insertSpecimens(specimensWithPoints.map { it.specimen })
        // Clear old points for all specimens in this test before inserting
        specimensWithPoints.forEach { deleteDataPointsForTest(it.specimen.specimenId) }
        // Insert all points for all specimens
        insertDataPoints(specimensWithPoints.flatMap { it.points })
    }
}
