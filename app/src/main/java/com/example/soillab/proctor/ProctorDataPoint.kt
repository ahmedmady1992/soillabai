package com.example.soillab.proctor

import kotlinx.serialization.Serializable

@Serializable
data class ProctorDataPoint(
    val wetSoilPlusMoldWeight: Double,
    val moistureContent: Double
)