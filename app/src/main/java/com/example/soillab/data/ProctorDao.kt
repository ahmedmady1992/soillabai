package com.example.soillab.data

import androidx.room.*
import com.example.soillab.proctor.ProctorReport
import kotlinx.coroutines.flow.Flow

@Dao
interface ProctorDao {
    // --- Proctor ---
    @Query("SELECT * FROM proctor_reports WHERE boreholeId = :boreholeId")
    fun getProctorReportsForBorehole(boreholeId: String): Flow<List<ProctorReport>>

    @Query("SELECT * FROM proctor_reports ORDER BY testDate DESC")
    fun getAllProctorReports(): Flow<List<ProctorReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertProctorReport(report: ProctorReport)

    @Delete
    suspend fun deleteProctorReport(report: ProctorReport)

    @Query("DELETE FROM proctor_reports WHERE id = :id")
    suspend fun deleteProctorReportById(id: String)

    @Query("SELECT * FROM proctor_reports WHERE id = :reportId")
    suspend fun getProctorReport(reportId: String): ProctorReport?
}