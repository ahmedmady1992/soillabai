package com.example.soillab.proctor

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

@Entity(tableName = "proctor_reports")
@Serializable
data class ProctorReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val sampleNo: String,
    val testDate: Instant = Instant.now(),
    val testType: ProctorTestType,
    val moldWeight: Double,
    val moldVolume: Double,
    val specificGravity: Double? = null,
    val dataPoints: List<ProctorDataPoint> = emptyList(),
    val result: ProctorResult? = null,
    val createdAt: Instant = Instant.now()
)