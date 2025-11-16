package com.example.soillab.data

import androidx.room.*
import com.example.soillab.liquidlimittest.AtterbergReport
import kotlinx.coroutines.flow.Flow

@Dao
interface AtterbergDao {
    // --- Atterberg ---
    @Query("SELECT * FROM atterberg_reports WHERE boreholeId = :boreholeId")
    fun getAtterbergReportsForBorehole(boreholeId: String): Flow<List<AtterbergReport>>

    @Query("SELECT * FROM atterberg_reports ORDER BY testDate DESC")
    fun getAllAtterbergReports(): Flow<List<AtterbergReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAtterbergReport(report: AtterbergReport)

    @Delete
    suspend fun deleteAtterbergReport(report: AtterbergReport)

    @Query("DELETE FROM atterberg_reports WHERE id = :id")
    suspend fun deleteAtterbergReportById(id: String)

    @Query("SELECT * FROM atterberg_reports WHERE id = :id")
    suspend fun getAtterbergReport(id: String): AtterbergReport?
}