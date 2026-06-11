package com.example.soillab.specificgravity

import kotlinx.serialization.Serializable

@Serializable
data class GsResult(
    // Fine Soil (Pycnometer)
    val specificGravityAt20C: Double = 0.0,
    val massOfSoil: Double = 0.0,
    val specificGravityAtTempT: Double = 0.0,
    val testTemperature: Double = 20.0,
    val correctionFactorK: Double = 1.0,
    val standardDeviation: Double = 0.0,
    
    // Coarse Aggregate (ASTM C127)
    val bulkSpecificGravity: Double? = null,      // Oven-Dry Basis
    val bulkSpecificGravitySSD: Double? = null,   // SSD Basis
    val apparentSpecificGravity: Double? = null,
    val absorptionPercent: Double? = null,

    val warnings: List<String> = emptyList()
)
