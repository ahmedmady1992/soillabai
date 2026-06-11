package com.example.soillab.specificgravity

import kotlinx.serialization.Serializable

import java.util.UUID

@Serializable
data class GsFineSoilData(
    val id: String = UUID.randomUUID().toString(),
    val massPycnometer: String = "",
    val massPycnometerSoil: String = "",
    val massPycnometerSoilWater: String = "",
    val massPycnometerWater: String = "",
    val temperature: Double = 22.0
)
