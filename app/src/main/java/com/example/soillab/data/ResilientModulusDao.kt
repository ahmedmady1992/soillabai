package com.example.soillab.data

import androidx.room.*
import com.example.soillab.resilientmodulus.ResilientModulusReport
import kotlinx.coroutines.flow.Flow

@Dao
interface ResilientModulusDao {

    @Query("SELECT * FROM resilient_modulus_reports WHERE boreholeId = :boreholeId")
    fun getResilientModulusReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>>

    @Query("SELECT * FROM resilient_modulus_reports ORDER BY info_testDate DESC")
    fun getAllResilientModulusReports(): Flow<List<ResilientModulusReport>>

    @Query("SELECT * FROM resilient_modulus_reports WHERE id = :id")
    suspend fun getResilientModulusReport(id: String): ResilientModulusReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResilientModulusReport(report: ResilientModulusReport)

    @Delete
    suspend fun deleteResilientModulusReport(report: ResilientModulusReport)

    @Query("DELETE FROM resilient_modulus_reports WHERE id = :id")
    suspend fun deleteResilientModulusReportById(id: String)
}
