package com.example.soillab.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface CoreDao {

    // --- Core Project & Borehole Operations ---
    @Query("SELECT * FROM projects ORDER BY dateCreated DESC")
    fun getAllProjects(): Flow<List<Project>>

    @Query("SELECT * FROM projects WHERE id = :id")
    suspend fun getProjectById(id: String): Project?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProject(project: Project)

    @Delete
    suspend fun deleteProject(project: Project)

    @Query("DELETE FROM projects WHERE id = :projectId")
    suspend fun deleteProjectById(projectId: String)

    @Query("SELECT * FROM boreholes WHERE projectId = :projectId")
    fun getBoreholesForProject(projectId: String): Flow<List<Borehole>>

    @Query("SELECT * FROM boreholes ORDER BY dateCreated DESC")
    fun getAllBoreholes(): Flow<List<Borehole>>

    @Query("SELECT * FROM boreholes WHERE id = :id")
    fun getBoreholeFlow(id: String): Flow<Borehole?>

    @Query("SELECT * FROM boreholes WHERE id = :id")
    suspend fun getBoreholeById(id: String): Borehole?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertBorehole(borehole: Borehole)

    @Update
    suspend fun updateBorehole(borehole: Borehole)

    @Delete
    suspend fun deleteBorehole(borehole: Borehole)

    @Query("DELETE FROM boreholes WHERE id = :boreholeId")
    suspend fun deleteBoreholeById(boreholeId: String)

    // --- Custom Specifications ---
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCustomSpec(spec: Specification)

    @Delete
    suspend fun deleteCustomSpec(spec: Specification)

    @Query("SELECT * FROM custom_specifications WHERE isCustom = 1 ORDER BY name ASC")
    fun getAllCustomSpecs(): Flow<List<Specification>>

    // ==========================================
    // === NEW SUMMARY OPERATIONS ===
    // ==========================================

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReportSummary(summary: ReportSummary)

    @Query("DELETE FROM report_summaries WHERE reportId = :reportId")
    suspend fun deleteReportSummary(reportId: String)

    @Query("SELECT * FROM report_summaries WHERE boreholeId = :boreholeId ORDER BY testDate DESC")
    fun getReportSummariesForBorehole(boreholeId: String): Flow<List<ReportSummary>>

    // 🟢 1. جلب أحدث التقارير في كامل التطبيق (لشاشة Reports Hub)
    @Query("SELECT * FROM report_summaries ORDER BY testDate DESC LIMIT 100")
    fun getAllRecentSummaries(): Flow<List<ReportSummary>>

    // 🟢 2. البحث في التقارير (لشاشة Search)
    @Query("""
        SELECT * FROM report_summaries 
        WHERE sampleNo LIKE '%' || :query || '%' 
        OR summaryText LIKE '%' || :query || '%' 
        OR testDate LIKE '%' || :query || '%'
    """)
    fun searchReports(query: String): Flow<List<ReportSummary>>
}