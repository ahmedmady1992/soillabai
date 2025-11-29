package com.example.soillab.hydrometer

import kotlinx.serialization.Serializable

@Serializable
data class HydrometerResultPoint(
    val dMm: Double,
    val percentFiner: Double
)