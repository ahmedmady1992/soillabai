package com.example.soillab.data

import androidx.room.*
import com.example.soillab.fielddensity.SandConeReport
import kotlinx.coroutines.flow.Flow

@Dao
interface SandConeDao {
    // --- Sand Cone ---
    @Query("SELECT * FROM sand_cone_reports WHERE boreholeId = :boreholeId")
    fun getSandConeReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>>

    @Query("SELECT * FROM sand_cone_reports ORDER BY testDate DESC")
    fun getAllSandConeReports(): Flow<List<SandConeReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSandConeReport(report: SandConeReport)

    @Delete
    suspend fun deleteSandConeReport(report: SandConeReport)

    @Query("DELETE FROM sand_cone_reports WHERE id = :id")
    suspend fun deleteSandConeReportById(id: String)

    @Query("SELECT * FROM sand_cone_reports WHERE id = :reportId")
    suspend fun getSandConeReport(reportId: String?): SandConeReport?
}