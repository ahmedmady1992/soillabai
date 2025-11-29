package com.example.soillab.data

import androidx.room.*
import com.example.soillab.dcp.DcpReport
import kotlinx.coroutines.flow.Flow

@Dao
interface DcpDao {

    @Query("SELECT * FROM dcp_reports WHERE boreholeId = :boreholeId")
    fun getDcpReportsForBorehole(boreholeId: String): Flow<List<DcpReport>>

    @Query("SELECT * FROM dcp_reports ORDER BY info_testDate DESC")
    fun getAllDcpReports(): Flow<List<DcpReport>>

    @Query("SELECT * FROM dcp_reports WHERE id = :id")
    suspend fun getDcpReportById(id: String): DcpReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertDcpReport(report: DcpReport)

    @Delete
    suspend fun deleteDcpReport(report: DcpReport)

    @Query("DELETE FROM dcp_reports WHERE id = :id")
    suspend fun deleteDCPReportById(id: String)
}
