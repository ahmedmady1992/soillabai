package com.example.soillab.data

import androidx.room.*
import com.example.soillab.hydrometer.HydrometerReport
import kotlinx.coroutines.flow.Flow

@Dao
interface HydrometerDao {

    @Query("SELECT * FROM hydrometer_reports WHERE boreholeId = :boreholeId")
    fun getHydrometerReportsForBorehole(boreholeId: String): Flow<List<HydrometerReport>>

    @Query("SELECT * FROM hydrometer_reports ORDER BY info_testDate DESC")
    fun getAllHydrometerReports(): Flow<List<HydrometerReport>>

    @Query("SELECT * FROM hydrometer_reports WHERE id = :id")
    suspend fun getHydrometerReportById(id: String?): HydrometerReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertHydrometerReport(report: HydrometerReport)

    @Delete
    suspend fun deleteHydrometerReport(report: HydrometerReport)

    @Query("DELETE FROM hydrometer_reports WHERE id = :id")
    suspend fun deleteHydrometerReportById(id: String)
}
