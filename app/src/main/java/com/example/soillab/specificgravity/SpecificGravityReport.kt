package com.example.soillab.specificgravity

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

@Entity(tableName = "gs_reports")
@Serializable
data class SpecificGravityReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val sampleNo: String,
    val testDate: Instant = Instant.now(),
    val testType: GsTestType,
    val fineSoilData: GsFineSoilData? = null,
    val coarseSoilData: GsCoarseSoilData? = null,
    val result: GsResult? = null,
    val createdAt: Instant = Instant.now()
)