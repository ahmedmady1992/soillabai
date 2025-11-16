package com.example.soillab.data

import androidx.room.*
import com.example.soillab.cbr.CBRReport
import kotlinx.coroutines.flow.Flow

@Dao
interface CBRDao {
    // --- CBR ---
    @Query("SELECT * FROM cbr_reports WHERE boreholeId = :boreholeId")
    fun getCBRReportsForBorehole(boreholeId: String): Flow<List<CBRReport>>

    @Query("SELECT * FROM cbr_reports ORDER BY testDate DESC")
    fun getAllCbrReports(): Flow<List<CBRReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCbrReport(report: CBRReport)

    @Delete
    suspend fun deleteCbrReport(report: CBRReport)

    @Query("DELETE FROM cbr_reports WHERE id = :id")
    suspend fun deleteCbrReportById(id: String)

    @Query("SELECT * FROM cbr_reports WHERE id = :reportId")
    suspend fun getCbrReport(reportId: String): CBRReport?
}