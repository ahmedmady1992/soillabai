package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ParticleShapeDao {

    @Transaction
    @Query("SELECT * FROM particle_shape_tests WHERE userId = :userId")
    fun getAllParticleShapeTestsWithDetails(userId: String): Flow<List<ParticleShapeTest>>

    @Transaction
    @Query("SELECT * FROM particle_shape_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getParticleShapeTestById(testId: String, userId: String): ParticleShapeTest?

    @Delete
    suspend fun deleteParticleShapeTest(test: ParticleShapeTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM particle_shape_tests WHERE testId = :testId AND userId = :userId")
    suspend fun getParticleShapeTestWithDetails(testId: String, userId: String): ParticleShapeTest?

    @Transaction
    @Query("SELECT * FROM particle_shape_tests WHERE boreholeId = :boreholeId AND userId = :userId")
    fun getTestsForBorehole(boreholeId: String, userId: String): Flow<List<ParticleShapeTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: ParticleShapeTest)

    @Query("DELETE FROM particle_shape_tests WHERE testId = :testId AND userId = :userId")
    suspend fun deleteTestById(testId: String, userId: String)
}
