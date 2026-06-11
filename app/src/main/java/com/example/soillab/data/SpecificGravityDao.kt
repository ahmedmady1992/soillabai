package com.example.soillab.data

import androidx.room.*
import com.example.soillab.specificgravity.SpecificGravityTest
import com.example.soillab.specificgravity.SpecificGravityTestWithDetails
import com.example.soillab.specificgravity.GsTrialEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SpecificGravityDao {

    @Transaction
    @Query("SELECT * FROM specific_gravity_tests WHERE userId = :userId")
    fun getAllSpecificGravityTestsWithDetails(userId: String): Flow<List<SpecificGravityTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: SpecificGravityTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTrials(trials: List<GsTrialEntity>)

    @Query("DELETE FROM gs_trials WHERE testId = :testId")
    suspend fun deleteTrialsForTest(testId: String)

    @Transaction
    suspend fun saveCompleteTest(test: SpecificGravityTest, trials: List<GsTrialEntity>) {
        saveTest(test)
        deleteTrialsForTest(test.testId)
        insertTrials(trials)
    }

    @Transaction
    @Query("SELECT * FROM specific_gravity_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getSpecificGravityTest(testId: String, userId: String): SpecificGravityTestWithDetails?

    @Transaction
    @Query("SELECT * FROM specific_gravity_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SpecificGravityTestWithDetails>>

    @Query("DELETE FROM specific_gravity_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
