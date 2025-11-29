package com.example.soillab.specificgravity

import kotlinx.serialization.Serializable

@Serializable
data class GsFineSoilData(
    val massPycnometer: String = "",
    val massPycnometerSoil: String = "",
    val massPycnometerSoilWater: String = "",
    val massPycnometerWater: String = "",
    val temperature: Double = 20.0
)
