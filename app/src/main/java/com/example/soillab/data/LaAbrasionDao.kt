package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.LAAbrasionReport
import kotlinx.coroutines.flow.Flow

@Dao
interface LaAbrasionDao {

    @Query("SELECT * FROM la_abrasion_reports WHERE boreholeId = :boreholeId")
    fun getLaAbrasionReportsForBorehole(boreholeId: String): Flow<List<LAAbrasionReport>>

    @Query("SELECT * FROM la_abrasion_reports ORDER BY info_testDate DESC")
    fun getAllLAAbrasionReports(): Flow<List<LAAbrasionReport>>

    @Query("SELECT * FROM la_abrasion_reports WHERE id = :id")
    suspend fun getLAAbrasionReport(id: String): LAAbrasionReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLAAbrasionReport(report: LAAbrasionReport)

    @Delete
    suspend fun deleteLAAbrasionReport(report: LAAbrasionReport)

    @Query("DELETE FROM la_abrasion_reports WHERE id = :id")
    suspend fun deleteLAAbrasionReportById(id: String)
}
