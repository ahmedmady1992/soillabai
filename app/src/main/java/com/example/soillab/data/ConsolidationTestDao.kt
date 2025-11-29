package com.example.soillab.data

import androidx.room.*
import com.example.soillab.consolidation.ConsolidationTestReport
import kotlinx.coroutines.flow.Flow

@Dao
interface ConsolidationTestDao {

    @Query("SELECT * FROM consolidation_test_reports WHERE boreholeId = :boreholeId")
    fun getConsolidationTestReportsForBorehole(boreholeId: String): Flow<List<ConsolidationTestReport>>

    @Query("SELECT * FROM consolidation_test_reports ORDER BY info_testDate DESC")
    fun getAllConsolidationTestReports(): Flow<List<ConsolidationTestReport>>

    @Query("SELECT * FROM consolidation_test_reports WHERE id = :id")
    suspend fun getConsolidationTestReport(id: String): ConsolidationTestReport?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsolidationTestReport(report: ConsolidationTestReport)

    @Delete
    suspend fun deleteConsolidationTestReport(report: ConsolidationTestReport)

    @Query("DELETE FROM consolidation_test_reports WHERE id = :id")
    suspend fun deleteConsolidationTestReportById(id: String)
}
