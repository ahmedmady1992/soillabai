package com.example.soillab.proctor

import kotlinx.serialization.Serializable

@Serializable
data class ProctorDataPoint(
    val moistureContent: Double = 0.0,
    val wetDensity: Double = 0.0,
    val dryDensity: Double = 0.0
)
