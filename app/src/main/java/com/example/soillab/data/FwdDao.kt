package com.example.soillab.data

import androidx.room.*
import com.example.soillab.fwd.FwdReport
import kotlinx.coroutines.flow.Flow

@Dao
interface FwdDao {

    @Query("SELECT * FROM fwd_reports WHERE info_projectId = :projectId")
    fun getFwdReportsForProject(projectId: String): Flow<List<FwdReport>>

    @Query("SELECT * FROM fwd_reports ORDER BY info_testDate DESC")
    fun getAllFwdReports(): Flow<List<FwdReport>>

    @Query("SELECT * FROM fwd_reports WHERE id = :id")
    suspend fun getFwdReportById(id: String): FwdReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFwdReport(report: FwdReport)

    @Delete
    suspend fun deleteFwdReport(report: FwdReport)

    @Query("DELETE FROM fwd_reports WHERE id = :id")
    suspend fun deleteFWDReportById(id: String)
}
