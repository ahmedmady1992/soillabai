package com.example.soillab.data

import androidx.room.*
import com.example.soillab.permeability.PermeabilityReport
import kotlinx.coroutines.flow.Flow

@Dao
interface PermeabilityDao {

    @Query("SELECT * FROM permeability_reports WHERE boreholeId = :boreholeId")
    fun getPermeabilityReportsForBorehole(boreholeId: String): Flow<List<PermeabilityReport>>

    @Query("SELECT * FROM permeability_reports ORDER BY info_testDate DESC")
    fun getAllPermeabilityReports(): Flow<List<PermeabilityReport>>

    @Query("SELECT * FROM permeability_reports WHERE id = :id")
    suspend fun getPermeabilityReportById(id: String): PermeabilityReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPermeabilityReport(report: PermeabilityReport)

    @Delete
    suspend fun deletePermeabilityReport(report: PermeabilityReport)

    @Query("DELETE FROM permeability_reports WHERE id = :id")
    suspend fun deletePermeabilityReportById(id: String)
}
