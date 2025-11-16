package com.example.soillab.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow
import com.example.soillab.dcp.DcpReport
import com.example.soillab.fwd.FwdReport
import com.example.soillab.resilientmodulus.ResilientModulusReport

// تجميع لاختبارات الأداء الميداني والمرونة

@Dao
interface DcpDao {
    // --- DCP ---
    @Query("SELECT * FROM dcp_reports WHERE boreholeId = :boreholeId")
    fun getDcpReportsForBorehole(boreholeId: String): Flow<List<DcpReport>>

    @Query("SELECT * FROM dcp_reports ORDER BY testDate DESC")
    fun getAllDcpReports(): Flow<List<DcpReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDcpReport(report: DcpReport)

    @Delete
    suspend fun deleteDcpReport(report: DcpReport)

    @Query("DELETE FROM dcp_reports WHERE id = :id")
    suspend fun deleteDCPReportById(id: String)

    @Query("SELECT * FROM dcp_reports WHERE id = :reportId")
    suspend fun getDcpReportById(reportId: String): DcpReport?
}

@Dao
interface FwdDao {
    // --- FWD ---
    @Query("SELECT * FROM fwd_reports WHERE projectId = :projectId")
    fun getFwdReportsForProject(projectId: String): Flow<List<FwdReport>>

    @Query("SELECT * FROM fwd_reports ORDER BY testDate DESC")
    fun getAllFwdReports(): Flow<List<FwdReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFwdReport(report: FwdReport)

    @Delete
    suspend fun deleteFwdReport(report: FwdReport)

    @Query("DELETE FROM fwd_reports WHERE id = :id")
    suspend fun deleteFWDReportById(id: String)

    @Query("SELECT * FROM fwd_reports WHERE id = :reportId")
    suspend fun getFwdReportById(reportId: String): FwdReport?
}

@Dao
interface ResilientModulusDao {
    // --- Resilient Modulus ---
    @Query("SELECT * FROM resilient_modulus_reports WHERE boreholeId = :boreholeId")
    fun getResilientModulusReportsForBorehole(boreholeId: String): Flow<List<ResilientModulusReport>>

    @Query("SELECT * FROM resilient_modulus_reports ORDER BY testDate DESC")
    fun getAllResilientModulusReports(): Flow<List<ResilientModulusReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertResilientModulusReport(report: ResilientModulusReport)

    @Delete
    suspend fun deleteResilientModulusReport(report: ResilientModulusReport)

    @Query("DELETE FROM resilient_modulus_reports WHERE id = :id")
    suspend fun deleteResilientModulusReportById(id: String)

    @Query("SELECT * FROM resilient_modulus_reports WHERE id = :reportId")
    suspend fun getResilientModulusReport(reportId: String): ResilientModulusReport?
}