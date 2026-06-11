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

    @Query("DELETE FROM report_summaries WHERE reportId = :reportId AND userId = :userId")
    suspend fun deleteReportSummary(reportId: String, userId: String)

    @Query("SELECT * FROM report_summaries WHERE boreholeId = :boreholeId AND userId = :userId AND deletedAt IS NULL ORDER BY testDateLong DESC")
    fun getReportSummariesForBorehole(boreholeId: String, userId: String): Flow<List<ReportSummary>>

    @Query("SELECT * FROM report_summaries WHERE userId = :userId AND deletedAt IS NULL ORDER BY testDateLong DESC LIMIT 100")
    fun getAllRecentSummaries(userId: String): Flow<List<ReportSummary>>

    @Query("""
        SELECT * FROM report_summaries 
        WHERE userId = :userId AND deletedAt IS NULL AND (
           sampleNo LIKE '%' || :query || '%' 
           OR summaryText LIKE '%' || :query || '%' 
           OR testType LIKE '%' || :query || '%'
        )
        ORDER BY testDateLong DESC
    """)
    fun searchReports(query: String, userId: String): Flow<List<ReportSummary>>

    @Query("UPDATE report_summaries SET isSynced = :isSynced WHERE reportId = :reportId AND userId = :userId")
    suspend fun updateSyncStatus(reportId: String, userId: String, isSynced: Boolean)

    @Query("SELECT * FROM report_summaries WHERE reportId = :reportId AND userId = :userId AND deletedAt IS NULL")
    suspend fun getReportSummaryById(reportId: String, userId: String): ReportSummary?

    @Query("SELECT * FROM report_summaries WHERE userId = :userId AND deletedAt IS NULL ORDER BY testDateLong DESC")
    fun getAllRecentSummariesPaging(userId: String): androidx.paging.PagingSource<Int, ReportSummary>

    @Query("""
        SELECT * FROM report_summaries 
        WHERE userId = :userId AND deletedAt IS NULL AND (
           sampleNo LIKE '%' || :query || '%' 
           OR summaryText LIKE '%' || :query || '%' 
           OR testType LIKE '%' || :query || '%'
        )
        ORDER BY testDateLong DESC
    """)
    fun searchReportsPaging(query: String, userId: String): androidx.paging.PagingSource<Int, ReportSummary>
}
