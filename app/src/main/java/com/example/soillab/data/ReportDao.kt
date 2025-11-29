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

    @Query("SELECT * FROM custom_specifications WHERE isCustom = 1 ORDER BY name ASC")
    fun getAllCustomSpecs(): Flow<List<Specification>>

    // ==========================================
    // 3. ملخصات التقارير (Report Summaries)
    // ==========================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReportSummary(summary: ReportSummary)

    @Query("DELETE FROM report_summaries WHERE reportId = :reportId")
    suspend fun deleteReportSummary(reportId: String)
    @Query("SELECT * FROM report_summaries WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getReportSummariesForBorehole(boreholeId: String): Flow<List<ReportSummary>>

    @Query("SELECT * FROM report_summaries ORDER BY testDate DESC")
    fun getAllRecentSummariesPaging(): PagingSource<Int, ReportSummary>

    @Query("SELECT * FROM report_summaries ORDER BY testDate DESC LIMIT 100")
    fun getAllRecentSummaries(): Flow<List<ReportSummary>>

    @Query("""
        SELECT * FROM report_summaries 
        WHERE sampleNo LIKE '%' || :query || '%' 
        OR summaryText LIKE '%' || :query || '%' 
        OR testDate LIKE '%' || :query || '%'
        ORDER BY testDate DESC
    """)
    fun searchReportsPaging(query: String): PagingSource<Int, ReportSummary>

    @Query("""
        SELECT * FROM report_summaries 
        WHERE sampleNo LIKE '%' || :query || '%' 
        OR summaryText LIKE '%' || :query || '%' 
        OR testDate LIKE '%' || :query || '%'
    """)
    fun searchReports(query: String): Flow<List<ReportSummary>>

    // ==========================================
    // 4. التقارير التفصيلية (Report Entities)
    // ==========================================
}
