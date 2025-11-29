package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.ClayLumpsReport
import kotlinx.coroutines.flow.Flow

@Dao
interface ClayLumpsDao {

    @Query("SELECT * FROM clay_lumps_reports WHERE boreholeId = :boreholeId")
    fun getClayLumpsReportsForBorehole(boreholeId: String): Flow<List<ClayLumpsReport>>

    @Query("SELECT * FROM clay_lumps_reports ORDER BY info_testDate DESC")
    fun getAllClayLumpsReports(): Flow<List<ClayLumpsReport>>

    @Query("SELECT * FROM clay_lumps_reports WHERE id = :id")
    suspend fun getClayLumpsReport(id: String): ClayLumpsReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertClayLumpsReport(report: ClayLumpsReport)

    @Delete
    suspend fun deleteClayLumpsReport(report: ClayLumpsReport)

    @Query("DELETE FROM clay_lumps_reports WHERE id = :id")
    suspend fun deleteClayLumpsReportById(id: String)
}
