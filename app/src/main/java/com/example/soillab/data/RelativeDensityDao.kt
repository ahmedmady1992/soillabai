package com.example.soillab.data

import androidx.room.*
import com.example.soillab.relativesandtest.RelativeDensityReport
import kotlinx.coroutines.flow.Flow

@Dao
interface RelativeDensityDao {

    @Query("SELECT * FROM relative_density_reports WHERE boreholeId = :boreholeId")
    fun getReportsForBorehole(boreholeId: String): Flow<List<RelativeDensityReport>>

    @Query("SELECT * FROM relative_density_reports ORDER BY info_testDate DESC")
    fun getAllReports(): Flow<List<RelativeDensityReport>>

    @Query("SELECT * FROM relative_density_reports WHERE id = :id")
    suspend fun getReportById(id: String): RelativeDensityReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: RelativeDensityReport)

    @Query("DELETE FROM relative_density_reports WHERE id = :id")
    suspend fun deleteReportById(id: String)
}
