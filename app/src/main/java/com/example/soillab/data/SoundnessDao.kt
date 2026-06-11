package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundnessDao {

    @Transaction
    @Query("SELECT * FROM soundness_tests WHERE userId = :userId")
    fun getAllSoundnessTestsWithDetails(userId: String): Flow<List<SoundnessTestWithDetails>>

    @Transaction
    @Query("SELECT * FROM soundness_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getSoundnessTestById(testId: String, userId: String): SoundnessTestWithDetails?

    @Delete
    suspend fun deleteSoundnessTest(test: SoundnessTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM soundness_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getSoundnessTestWithDetails(testId: String, userId: String): SoundnessTestWithDetails?

    @Transaction
    @Query("SELECT * FROM soundness_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<SoundnessTestWithDetails>>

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

    @Query("DELETE FROM soundness_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}