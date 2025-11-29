package com.example.soillab.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReportSummaryDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReportSummary(summary: ReportSummary)

    @Query("DELETE FROM report_summaries WHERE reportId = :reportId")
    suspend fun deleteReportSummary(reportId: String)

    @Query("SELECT * FROM report_summaries WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getReportSummariesForBorehole(boreholeId: String): Flow<List<ReportSummary>>

    @Query("SELECT * FROM report_summaries ORDER BY testDate DESC LIMIT 100")
    fun getAllRecentSummaries(): Flow<List<ReportSummary>>

    @Query("""
        SELECT * FROM report_summaries 
        WHERE sampleNo LIKE '%' || :query || '%' 
        OR summaryText LIKE '%' || :query || '%' 
        OR testDate LIKE '%' || :query || '%'
    """)
    fun searchReports(query: String): Flow<List<ReportSummary>>
}