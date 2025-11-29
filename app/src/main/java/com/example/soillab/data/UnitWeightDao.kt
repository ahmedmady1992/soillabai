package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggregate.UnitWeightReport
import kotlinx.coroutines.flow.Flow

@Dao
interface UnitWeightDao {

    @Query("SELECT * FROM unit_weight_reports WHERE boreholeId = :boreholeId")
    fun getUnitWeightReportsForBorehole(boreholeId: String): Flow<List<UnitWeightReport>>

    @Query("SELECT * FROM unit_weight_reports ORDER BY info_testDate DESC")
    fun getAllUnitWeightReports(): Flow<List<UnitWeightReport>>

    @Query("SELECT * FROM unit_weight_reports WHERE id = :id")
    suspend fun getUnitWeightReportById(id: String): UnitWeightReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnitWeightReport(report: UnitWeightReport)

    @Delete
    suspend fun deleteUnitWeightReport(report: UnitWeightReport)

    @Query("DELETE FROM unit_weight_reports WHERE id = :id")
    suspend fun deleteUnitWeightReportById(id: String)
}
