package com.example.soillab.data

import androidx.room.*
import com.example.soillab.strength.MaterialStrengthReport
import kotlinx.coroutines.flow.Flow

@Dao
interface MaterialStrengthDao {

    @Query("SELECT * FROM material_strength_reports WHERE boreholeId = :boreholeId")
    fun getMaterialStrengthReportsForBorehole(boreholeId: String): Flow<List<MaterialStrengthReport>>

    @Query("SELECT * FROM material_strength_reports ORDER BY info_testDate DESC")
    fun getAllMaterialStrengthReports(): Flow<List<MaterialStrengthReport>>

    @Query("SELECT * FROM material_strength_reports WHERE id = :id")
    suspend fun getMaterialStrengthReportById(id: String): MaterialStrengthReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMaterialStrengthReport(report: MaterialStrengthReport)

    @Delete
    suspend fun deleteMaterialStrengthReport(report: MaterialStrengthReport)

    @Query("DELETE FROM material_strength_reports WHERE id = :id")
    suspend fun deleteMaterialStrengthReportById(id: String)
}
