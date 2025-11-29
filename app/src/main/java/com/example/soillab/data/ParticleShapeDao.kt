package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.ParticleShapeReport
import kotlinx.coroutines.flow.Flow

@Dao
interface ParticleShapeDao {

    @Query("SELECT * FROM particle_shape_reports WHERE boreholeId = :boreholeId")
    fun getParticleShapeReportsForBorehole(boreholeId: String): Flow<List<ParticleShapeReport>>

    @Query("SELECT * FROM particle_shape_reports ORDER BY info_testDate DESC")
    fun getAllParticleShapeReports(): Flow<List<ParticleShapeReport>>

    @Query("SELECT * FROM particle_shape_reports WHERE id = :id")
    suspend fun getParticleShapeReport(id: String): ParticleShapeReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertParticleShapeReport(report: ParticleShapeReport)

    @Delete
    suspend fun deleteParticleShapeReport(report: ParticleShapeReport)

    @Query("DELETE FROM particle_shape_reports WHERE id = :id")
    suspend fun deleteParticleShapeReportById(id: String)
}
