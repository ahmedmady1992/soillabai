package com.example.soillab.data

import androidx.room.*
import com.example.soillab.sieveanalysis.SieveAnalysisReport
import kotlinx.coroutines.flow.Flow

@Dao
interface SieveAnalysisDao {
    // --- Sieve Analysis ---
    @Query("SELECT * FROM sieve_reports WHERE boreholeId = :boreholeId")
    fun getSieveAnalysisReportsForBorehole(boreholeId: String): Flow<List<SieveAnalysisReport>>

    @Query("SELECT * FROM sieve_reports ORDER BY testDate DESC")
    fun getAllSieveAnalysisReports(): Flow<List<SieveAnalysisReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSieveAnalysisReport(report: SieveAnalysisReport)

    @Delete
    suspend fun deleteSieveAnalysisReport(report: SieveAnalysisReport)

    @Query("DELETE FROM sieve_reports WHERE id = :id")
    suspend fun deleteSieveReportById(id: String)

    @Query("SELECT * FROM sieve_reports WHERE id = :reportId")
    suspend fun getSieveAnalysisReportById(reportId: String): SieveAnalysisReport?
}