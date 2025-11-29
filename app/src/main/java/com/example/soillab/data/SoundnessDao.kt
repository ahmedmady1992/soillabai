package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundnessDao {

    @Transaction
    @Query("SELECT * FROM soundness_tests")
    fun getAllSoundnessTestsWithDetails(): Flow<List<SoundnessTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM soundness_tests WHERE testId = :testId")
    suspend fun getSoundnessTestById(testId: String): SoundnessTestWithDetails?

    @Delete
    suspend fun deleteSoundnessTest(test: SoundnessTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM soundness_tests WHERE testId = :testId")
    suspend fun getSoundnessTestWithDetails(testId: String): SoundnessTestWithDetails?

    @Transaction
    @Query("SELECT * FROM soundness_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<SoundnessTestWithDetails>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: SoundnessTest)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFractions(fractions: List<SoundnessFractionEntity>)

    @Query("DELETE FROM soundness_fractions WHERE testId = :testId")
    suspend fun deleteFractionsForTest(testId: String)

    @Transaction
    suspend fun saveCompleteTest(
        test: SoundnessTest,
        fractions: List<SoundnessFractionEntity>
    ) {
        deleteFractionsForTest(test.testId)
        saveTest(test)
        insertFractions(fractions)
    }

    @Query("DELETE FROM soundness_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}