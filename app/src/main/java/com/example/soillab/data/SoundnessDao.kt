package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.SoundnessReport
import kotlinx.coroutines.flow.Flow

@Dao
interface SoundnessDao {

    @Query("SELECT * FROM soundness_reports WHERE boreholeId = :boreholeId")
    fun getSoundnessReportsForBorehole(boreholeId: String): Flow<List<SoundnessReport>>

    @Query("SELECT * FROM soundness_reports ORDER BY info_testDate DESC")
    fun getAllSoundnessReports(): Flow<List<SoundnessReport>>

    @Query("SELECT * FROM soundness_reports WHERE id = :id")
    suspend fun getSoundnessReport(id: String): SoundnessReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSoundnessReport(report: SoundnessReport)

    @Delete
    suspend fun deleteSoundnessReport(report: SoundnessReport)

    @Query("DELETE FROM soundness_reports WHERE id = :id")
    suspend fun deleteSoundnessReportById(id: String)
}
