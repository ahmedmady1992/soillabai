package com.example.soillab.data

import androidx.room.*
import com.example.soillab.aggregate.AggregateSgReport
import com.example.soillab.aggregate.UnitWeightReport
import kotlinx.coroutines.flow.Flow

@Dao
interface AggregateReportDao {

    // Aggregate SG
    @Query("SELECT * FROM aggregate_sg_reports WHERE boreholeId = :boreholeId")
    fun getAggregateSgReportsForBorehole(boreholeId: String): Flow<List<AggregateSgReport>>

    @Query("SELECT * FROM aggregate_sg_reports ORDER BY info_testDate DESC")
    fun getAllAggregateSgReports(): Flow<List<AggregateSgReport>>

    @Query("SELECT * FROM aggregate_sg_reports WHERE id = :id")
    suspend fun getAggregateSgReportById(id: String): AggregateSgReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAggregateSgReport(report: AggregateSgReport)

    @Delete
    suspend fun deleteAggregateSgReport(report: AggregateSgReport)

    @Query("DELETE FROM aggregate_sg_reports WHERE id = :id")
    suspend fun deleteAggregateSgReportById(id: String)

    // Unit Weight Reports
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
