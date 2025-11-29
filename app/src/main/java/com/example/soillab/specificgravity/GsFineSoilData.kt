package com.example.soillab.specificgravity

import kotlinx.serialization.Serializable

@Serializable
data class GsFineSoilData(
    val pycnometerNumber: String,
    val massPycnometer: Double,
    val massPycnometerDrySoil: Double,
    val massPycnometerSoilWater: Double,
    val massPycnometerWater: Double,
    val testTemperature: Double
)