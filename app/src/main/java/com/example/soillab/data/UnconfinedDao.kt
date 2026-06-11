package com.example.soillab.data

import androidx.room.*
import com.example.soillab.unconfined.UnconfinedTest
import kotlinx.coroutines.flow.Flow

@Dao
interface UnconfinedDao {

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getUnconfinedTest(testId: String, userId: String): UnconfinedTest?

    @Transaction
    @Query("SELECT * FROM unconfined_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<UnconfinedTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: UnconfinedTest)

    @Query("DELETE FROM unconfined_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)


}
