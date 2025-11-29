package com.example.soillab.hydrometer

import kotlinx.serialization.Serializable

@Serializable
data class HydrometerReadingPoint(
    val timeMin: Double,
    val readingR: Double,
    val temperatureC: Double
)