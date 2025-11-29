package com.example.soillab.sieveanalysis

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

@Entity(tableName = "sieve_reports")
@Serializable
data class SieveAnalysisReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val sampleNo: String,
    val testDate: Instant = Instant.now(),
    val initialDryWeight: Double,
    val washedSample: Boolean = false,
    val dryWeightAfterWash: Double? = null,
    val sieveData: List<Sieve>,
    val classificationParameters: ClassificationParameters? = null,
    val result: SieveCalculationResult? = null,
    val createdAt: Instant = Instant.now(),
    val sampleType: SampleType = SampleType.SOIL
)