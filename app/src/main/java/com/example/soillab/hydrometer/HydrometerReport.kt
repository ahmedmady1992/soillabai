package com.example.soillab.hydrometer

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable
import java.time.Instant
import java.util.UUID

@Entity(tableName = "hydrometer_reports")
@Serializable
data class HydrometerReport(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val boreholeId: String? = null,
    val sampleNo: String,
    val testDate: Instant = Instant.now(),
    val hydrometerData: HydrometerData,
    val hydrometerReadings: List<HydrometerReadingPoint> = emptyList(),
    val result: HydrometerResult? = null,
    val createdAt: Instant = Instant.now()
)