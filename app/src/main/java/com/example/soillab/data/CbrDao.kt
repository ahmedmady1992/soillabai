package com.example.soillab.data

import androidx.room.*
import com.example.soillab.cbr.CBRReport
import kotlinx.coroutines.flow.Flow

@Dao
interface CbrDao {

    @Query("SELECT * FROM cbr_reports WHERE boreholeId = :boreholeId")
    fun getCBRReportsForBorehole(boreholeId: String): Flow<List<CBRReport>>

    @Query("SELECT * FROM cbr_reports ORDER BY info_testDate DESC")
    fun getAllCbrReports(): Flow<List<CBRReport>>

    @Query("SELECT * FROM cbr_reports WHERE id = :id")
    suspend fun getCbrReport(id: String): CBRReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCbrReport(report: CBRReport)

    @Delete
    suspend fun deleteCbrReport(report: CBRReport)

    @Query("DELETE FROM cbr_reports WHERE id = :id")
    suspend fun deleteCbrReportById(id: String)
}
