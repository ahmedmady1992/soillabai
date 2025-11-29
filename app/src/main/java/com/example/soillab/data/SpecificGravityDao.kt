package com.example.soillab.data

import androidx.room.*
import com.example.soillab.specificgravity.SpecificGravityReport
import kotlinx.coroutines.flow.Flow

@Dao
interface SpecificGravityDao {

    @Query("SELECT * FROM gs_reports WHERE boreholeId = :boreholeId")
    fun getSpecificGravityReportsForBorehole(boreholeId: String): Flow<List<SpecificGravityReport>>

    @Query("SELECT * FROM gs_reports ORDER BY info_testDate DESC")
    fun getAllSpecificGravityReports(): Flow<List<SpecificGravityReport>>

    @Query("SELECT * FROM gs_reports WHERE id = :id")
    suspend fun getSpecificGravityReport(id: String): SpecificGravityReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSpecificGravityReport(report: SpecificGravityReport)

    @Delete
    suspend fun deleteSpecificGravityReport(report: SpecificGravityReport)

    @Query("DELETE FROM gs_reports WHERE id = :id")
    suspend fun deleteSpecificGravityReportById(id: String)
}
