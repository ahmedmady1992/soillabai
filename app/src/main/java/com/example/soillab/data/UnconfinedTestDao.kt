package com.example.soillab.data

import androidx.room.*
import com.example.soillab.unconfined.UnconfinedTestReport
import kotlinx.coroutines.flow.Flow

@Dao
interface UnconfinedTestDao {

    @Query("SELECT * FROM unconfined_test_reports WHERE boreholeId = :boreholeId")
    fun getUnconfinedTestReportsForBorehole(boreholeId: String): Flow<List<UnconfinedTestReport>>

    @Query("SELECT * FROM unconfined_test_reports ORDER BY info_testDate DESC")
    fun getAllUnconfinedTestReports(): Flow<List<UnconfinedTestReport>>

    @Query("SELECT * FROM unconfined_test_reports WHERE id = :id")
    suspend fun getUnconfinedTestReport(id: String): UnconfinedTestReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertUnconfinedTestReport(report: UnconfinedTestReport)

    @Delete
    suspend fun deleteUnconfinedTestReport(report: UnconfinedTestReport)

    @Query("DELETE FROM unconfined_test_reports WHERE id = :id")
    suspend fun deleteUnconfinedTestReportById(id: String)
}
