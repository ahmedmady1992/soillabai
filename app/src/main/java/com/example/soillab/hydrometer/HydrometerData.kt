package com.example.soillab.hydrometer

import com.example.soillab.data.HydrometerReadingPoint
import java.util.UUID

// Data class for UI state of a single reading
data class HydrometerReading(
    val id: String = UUID.randomUUID().toString(),
    val elapsedTime: String = "",
    val hydrometerReading: String = "",
    val temperature: String = ""
)

// Data class to pass data to the calculation logic
data class HydrometerData(
    val hydrometerType: HydrometerType,
    val soilWeight: String,
    val specificGravity: String,
    val hygroscopicMoisture: String,
    val dispersingAgentCorrection: String,
    val meniscusCorrection: String,
    val zeroCorrection: String,
    val testTemperature: String,
    val hydrometerReadings: List<HydrometerReadingPoint>
)
