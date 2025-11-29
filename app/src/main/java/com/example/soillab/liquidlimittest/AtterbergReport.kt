package com.example.soillab.liquidlimittest

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.soillab.reports.Report // Ensure this import is correct
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

@Entity(tableName = "atterberg_reports")
@Serializable
data class AtterbergReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String,
    val sampleNo: String,
    val testDate: Instant = Instant.now(),
    val liquidLimitSamples: List<LiquidLimitSample> = emptyList(),
    val plasticLimitSamples: List<PlasticLimitSample> = emptyList(),
    val result: CalculationResult? = null
)