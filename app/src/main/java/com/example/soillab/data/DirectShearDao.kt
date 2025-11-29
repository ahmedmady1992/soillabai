package com.example.soillab.data

import androidx.room.*
import com.example.soillab.directshear.DirectShearReport
import kotlinx.coroutines.flow.Flow

@Dao
interface DirectShearDao {

    @Query("SELECT * FROM direct_shear_reports WHERE boreholeId = :boreholeId")
    fun getDirectShearReportsForBorehole(boreholeId: String): Flow<List<DirectShearReport>>

    @Query("SELECT * FROM direct_shear_reports ORDER BY info_testDate DESC")
    fun getAllDirectShearReports(): Flow<List<DirectShearReport>>

    @Query("SELECT * FROM direct_shear_reports WHERE id = :id")
    suspend fun getDirectShearReport(id: String): DirectShearReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDirectShearReport(report: DirectShearReport)

    @Delete
    suspend fun deleteDirectShearReport(report: DirectShearReport)

    @Query("DELETE FROM direct_shear_reports WHERE id = :id")
    suspend fun deleteDirectShearReportById(id: String)
}
