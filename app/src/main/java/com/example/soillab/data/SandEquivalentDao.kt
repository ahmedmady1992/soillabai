package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggquality.SandEquivalentReport
import kotlinx.coroutines.flow.Flow

@Dao
interface SandEquivalentDao {

    @Query("SELECT * FROM sand_equivalent_reports WHERE boreholeId = :boreholeId")
    fun getSandEquivalentReportsForBorehole(boreholeId: String): Flow<List<SandEquivalentReport>>

    @Query("SELECT * FROM sand_equivalent_reports ORDER BY info_testDate DESC")
    fun getAllSandEquivalentReports(): Flow<List<SandEquivalentReport>>

    @Query("SELECT * FROM sand_equivalent_reports WHERE id = :id")
    suspend fun getSandEquivalentReport(id: String): SandEquivalentReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSandEquivalentReport(report: SandEquivalentReport)

    @Delete
    suspend fun deleteSandEquivalentReport(report: SandEquivalentReport)

    @Query("DELETE FROM sand_equivalent_reports WHERE id = :id")
    suspend fun deleteSandEquivalentReportById(id: String)
}
