package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.*
import kotlinx.coroutines.flow.Flow

@Dao
interface ParticleShapeDao {

    @Transaction
    @Query("SELECT * FROM particle_shape_tests")
    fun getAllParticleShapeTestsWithDetails(): Flow<List<ParticleShapeTest>>

    @Transaction
    @Query("SELECT * FROM particle_shape_tests WHERE testId = :testId")
    suspend fun getParticleShapeTestById(testId: String): ParticleShapeTest?

    @Delete
    suspend fun deleteParticleShapeTest(test: ParticleShapeTest)

    // --- NEW Safe DAO Methods ---

    @Transaction
    @Query("SELECT * FROM particle_shape_tests WHERE testId = :testId")
    suspend fun getParticleShapeTestWithDetails(testId: String): ParticleShapeTest?

    @Transaction
    @Query("SELECT * FROM particle_shape_tests WHERE boreholeId = :boreholeId")
    fun getTestsForBorehole(boreholeId: String): Flow<List<ParticleShapeTest>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveTest(test: ParticleShapeTest)

    @Query("DELETE FROM particle_shape_tests WHERE testId = :testId")
    suspend fun deleteTestById(testId: String)
}
