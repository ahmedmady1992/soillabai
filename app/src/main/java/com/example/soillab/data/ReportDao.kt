package com.example.soillab.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import androidx.paging.PagingSource



@Dao
interface ReportDao {

    // ==========================================
    // 2. المواصفات المخصصة (Specifications)
    // ==========================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomSpec(spec: Specification)

    @Delete
    suspend fun deleteCustomSpec(spec: Specification)

    @Query("SELECT * FROM custom_specifications WHERE (isCustom = 1 AND userId = :userId) OR (isCustom = 0) ORDER BY name ASC")
    fun getAllCustomSpecs(userId: String): Flow<List<Specification>>

    // ==========================================
    // 3. ملخصات التقارير (Report Summaries)
    // ==========================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReportSummary(summary: ReportSummary)

    @Query("DELETE FROM report_summaries WHERE reportId = :reportId AND userId = :userId")
    suspend fun deleteReportSummary(reportId: String, userId: String)

    @Query("UPDATE report_summaries SET isSynced = :isSynced WHERE reportId = :reportId AND userId = :userId")
    suspend fun updateSyncStatus(reportId: String, userId: String, isSynced: Boolean)

    @Query("SELECT * FROM report_summaries WHERE boreholeId = :boreholeId AND userId = :userId ORDER BY testDate DESC")
    fun getReportSummariesForBorehole(boreholeId: String, userId: String): Flow<List<ReportSummary>>

    @Query("SELECT * FROM report_summaries WHERE userId = :userId ORDER BY testDate DESC")
    fun getAllRecentSummariesPaging(userId: String): PagingSource<Int, ReportSummary>

    @Query("SELECT * FROM report_summaries WHERE userId = :userId ORDER BY testDate DESC LIMIT 100")
    fun getAllRecentSummaries(userId: String): Flow<List<ReportSummary>>

    @Query("""
        SELECT * FROM report_summaries 
        WHERE userId = :userId AND (
           sampleNo LIKE '%' || :query || '%' 
           OR summaryText LIKE '%' || :query || '%' 
           OR testDate LIKE '%' || :query || '%'
        )
        ORDER BY testDate DESC
    """)
    fun searchReportsPaging(query: String, userId: String): PagingSource<Int, ReportSummary>

    @Query("""
        SELECT * FROM report_summaries 
        WHERE userId = :userId AND (
           sampleNo LIKE '%' || :query || '%' 
           OR summaryText LIKE '%' || :query || '%' 
           OR testDate LIKE '%' || :query || '%'
        )
    """)
    fun searchReports(query: String, userId: String): Flow<List<ReportSummary>>

    // ==========================================
    // 4. التقارير التفصيلية (Report Entities)
    // ==========================================
}
