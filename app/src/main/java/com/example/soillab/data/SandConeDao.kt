package com.example.soillab.data

import androidx.room.*
import com.example.soillab.fielddensity.SandConeReport
import kotlinx.coroutines.flow.Flow

@Dao
interface SandConeDao {

    @Query("SELECT * FROM sand_cone_reports WHERE boreholeId = :boreholeId")
    fun getSandConeReportsForBorehole(boreholeId: String): Flow<List<SandConeReport>>

    @Query("SELECT * FROM sand_cone_reports ORDER BY info_testDate DESC")
    fun getAllSandConeReports(): Flow<List<SandConeReport>>

    @Query("SELECT * FROM sand_cone_reports WHERE id = :id")
    suspend fun getSandConeReport(id: String?): SandConeReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSandConeReport(report: SandConeReport)

    @Delete
    suspend fun deleteSandConeReport(report: SandConeReport)

    @Query("DELETE FROM sand_cone_reports WHERE id = :id")
    suspend fun deleteSandConeReportById(id: String)
}
