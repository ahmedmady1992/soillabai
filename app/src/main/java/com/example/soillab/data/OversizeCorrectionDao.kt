package com.example.soillab.data

import androidx.room.*
import com.example.soillab.correction.OversizeCorrectionReport
import kotlinx.coroutines.flow.Flow

@Dao
interface OversizeCorrectionDao {

    @Query("SELECT * FROM oversize_correction_reports WHERE boreholeId = :boreholeId")
    fun getOversizeCorrectionReportsForBorehole(boreholeId: String): Flow<List<OversizeCorrectionReport>>

    @Query("SELECT * FROM oversize_correction_reports ORDER BY info_testDate DESC")
    fun getAllOversizeCorrectionReports(): Flow<List<OversizeCorrectionReport>>

    @Query("SELECT * FROM oversize_correction_reports WHERE id = :id")
    suspend fun getOversizeCorrectionReport(id: String): OversizeCorrectionReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOversizeCorrectionReport(report: OversizeCorrectionReport)

    @Delete
    suspend fun deleteOversizeCorrectionReport(report: OversizeCorrectionReport)

    @Query("DELETE FROM oversize_correction_reports WHERE id = :id")
    suspend fun deleteOversizeCorrectionReportById(id: String)
}
