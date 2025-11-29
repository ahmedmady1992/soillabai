package com.example.soillab.data

import androidx.room.*
import com.example.soillab.triaxial.TriaxialTestReport
import kotlinx.coroutines.flow.Flow

@Dao
interface TriaxialTestDao {

    @Query("SELECT * FROM triaxial_test_reports WHERE boreholeId = :boreholeId")
    fun getTriaxialTestReportsForBorehole(boreholeId: String): Flow<List<TriaxialTestReport>>

    @Query("SELECT * FROM triaxial_test_reports ORDER BY info_testDate DESC")
    fun getAllTriaxialTestReports(): Flow<List<TriaxialTestReport>>

    @Query("SELECT * FROM triaxial_test_reports WHERE id = :id")
    suspend fun getTriaxialTestReport(id: String): TriaxialTestReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTriaxialTestReport(report: TriaxialTestReport)

    @Delete
    suspend fun deleteTriaxialTestReport(report: TriaxialTestReport)

    @Query("DELETE FROM triaxial_test_reports WHERE id = :id")
    suspend fun deleteTriaxialTestReportById(id: String)
}
