package com.example.soillab.consolidation

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.soillab.consolidation.ConsolidationTestReport

@Dao
interface ConsolidationDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertConsolidationTest(consolidationTestReport: ConsolidationTestReport)

    @Query("SELECT * FROM consolidation_test_reports WHERE id = :reportId")
    suspend fun getConsolidationTestById(reportId: String): ConsolidationTestReport?
}