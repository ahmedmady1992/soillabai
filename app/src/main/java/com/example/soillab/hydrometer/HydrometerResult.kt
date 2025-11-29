package com.example.soillab.hydrometer

import kotlinx.serialization.Serializable

@Serializable
data class HydrometerResult(
    val percentFiner: List<Double> = emptyList(),
    val dValues: List<Double> = emptyList(),
    val resultPoints: List<HydrometerResultPoint> = emptyList()
)