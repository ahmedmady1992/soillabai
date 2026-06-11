package com.example.soillab.liquidlimittest

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
data class LiquidLimitSample(
    val id: String = UUID.randomUUID().toString(),
    val sampleNumber: Int = 0,
    var blows: String = "",
    var waterContent: String = "",
    // Raw Weights
    var containerId: String = "",
    var massContainer: String = "",
    var massWetSoil: String = "",
    var massDrySoil: String = ""
)
